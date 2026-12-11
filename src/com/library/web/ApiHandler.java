package com.library.web;

import com.library.exception.ItemNotFoundException;
import com.library.exception.LibraryException;
import com.library.model.Book;
import com.library.model.Genre;
import com.library.model.LibraryItem;
import com.library.model.Loan;
import com.library.model.Magazine;
import com.library.model.Member;
import com.library.service.LibraryService;
import com.library.util.FileStorage;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * REST-style endpoints under /api. Every change is saved to disk straight away.
 *
 *   GET    /api/items?q=&show=all|available|loaned|BOOK|MAGAZINE
 *   POST   /api/items            type, title, author, year, genre, issue
 *   DELETE /api/items/{id}
 *   GET    /api/members
 *   POST   /api/members          name
 *   DELETE /api/members/{id}
 *   GET    /api/loans
 *   POST   /api/borrow           itemId, memberId
 *   POST   /api/return           itemId
 *   GET    /api/stats
 *   GET    /api/genres
 */
public class ApiHandler implements HttpHandler {

    private final LibraryService library;
    private final FileStorage storage;

    public ApiHandler(LibraryService library, FileStorage storage) {
        this.library = library;
        this.storage = storage;
    }

    @Override
    public void handle(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod();
        String path = ex.getRequestURI().getPath().replaceAll("/+$", "");
        Map<String, String> query = parseForm(ex.getRequestURI().getRawQuery());

        try {
            Object result;
            synchronized (library) {
                result = route(method, path, query, ex);
            }
            send(ex, 200, result);
        } catch (ItemNotFoundException e) {
            send(ex, 404, Json.obj("error", e.getMessage()));
        } catch (LibraryException | IllegalArgumentException e) {
            String msg = e instanceof NumberFormatException ? "Please enter a valid number" : e.getMessage();
            send(ex, 400, Json.obj("error", msg));
        } catch (Exception e) {
            e.printStackTrace();
            send(ex, 500, Json.obj("error", "Something went wrong on the server"));
        }
    }

    private Object route(String method, String path, Map<String, String> query, HttpExchange ex)
            throws Exception {
        String route = method + " " + path;

        if (route.equals("GET /api/items"))   return listItems(query.getOrDefault("q", ""),
                                                               query.getOrDefault("show", "all"));
        if (route.equals("GET /api/members")) return listMembers();
        if (route.equals("GET /api/loans"))   return listLoans();
        if (route.equals("GET /api/stats"))   return stats();
        if (route.equals("GET /api/genres"))  return genres();

        if (method.equals("POST")) {
            Map<String, String> form = parseForm(readBody(ex));
            Object out;
            switch (path) {
                case "/api/items":   out = addItem(form); break;
                case "/api/members": out = addMember(form); break;
                case "/api/borrow":  out = borrow(form); break;
                case "/api/return":  out = giveBack(form); break;
                default: throw new ItemNotFoundException("Endpoint", path);
            }
            save();
            return out;
        }

        if (method.equals("DELETE")) {
            if (path.startsWith("/api/items/")) {
                library.removeItem(path.substring("/api/items/".length()));
            } else if (path.startsWith("/api/members/")) {
                library.removeMember(path.substring("/api/members/".length()));
            } else {
                throw new ItemNotFoundException("Endpoint", path);
            }
            save();
            return Json.obj("ok", true);
        }

        throw new ItemNotFoundException("Endpoint", route);
    }

    // ---------- reading ----------

    private List<Object> listItems(String q, String show) {
        String k = q.trim().toLowerCase();
        return library.getAllItems().stream()
                .filter(i -> k.isEmpty()
                        || i.getTitle().toLowerCase().contains(k)
                        || i.getId().toLowerCase().contains(k)
                        || (i instanceof Book && ((Book) i).getAuthor().toLowerCase().contains(k)))
                .filter(i -> {
                    switch (show) {
                        case "available": return i.isAvailable();
                        case "loaned":    return !i.isAvailable();
                        case "BOOK":
                        case "MAGAZINE":  return i.getType().equals(show);
                        default:          return true;
                    }
                })
                .sorted()
                .map(this::itemJson)
                .collect(Collectors.toList());
    }

    private Map<String, Object> itemJson(LibraryItem i) {
        Map<String, Object> m = Json.obj(
                "id", i.getId(),
                "type", i.getType(),
                "title", i.getTitle(),
                "year", i.getYear(),
                "loanDays", i.getLoanDays(),
                "available", i.isAvailable());
        if (i instanceof Book) {
            Book b = (Book) i;
            m.put("author", b.getAuthor());
            m.put("genre", b.getGenre().getLabel());
        } else if (i instanceof Magazine) {
            m.put("issue", ((Magazine) i).getIssueNumber());
        }
        Loan loan = library.getLoan(i.getId());
        if (loan != null) {
            m.put("borrowedBy", memberName(loan.getMemberId()));
            m.put("dueDate", loan.getDueDate().toString());
            m.put("overdue", loan.isOverdue(LocalDate.now()));
        }
        return m;
    }

    private List<Object> listMembers() {
        List<Object> out = new ArrayList<>();
        for (Member m : library.getAllMembers()) {
            List<Object> titles = new ArrayList<>();
            for (String itemId : m.getBorrowedItemIds()) {
                try {
                    titles.add(Json.obj("id", itemId, "title", library.findItem(itemId).getTitle()));
                } catch (ItemNotFoundException ignored) {
                    // item removed from the catalogue; nothing to show
                }
            }
            out.add(Json.obj(
                    "id", m.getId(),
                    "name", m.getName(),
                    "limit", Member.MAX_BORROW_LIMIT,
                    "borrowed", titles,
                    "canBorrow", m.canBorrow()));
        }
        return out;
    }

    private List<Object> listLoans() {
        LocalDate today = LocalDate.now();
        return library.getActiveLoans().stream()
                .sorted((a, b) -> a.getDueDate().compareTo(b.getDueDate()))
                .map(l -> {
                    String title;
                    try { title = library.findItem(l.getItemId()).getTitle(); }
                    catch (ItemNotFoundException e) { title = l.getItemId(); }
                    return (Object) Json.obj(
                            "itemId", l.getItemId(),
                            "title", title,
                            "memberId", l.getMemberId(),
                            "memberName", memberName(l.getMemberId()),
                            "borrowDate", l.getBorrowDate().toString(),
                            "dueDate", l.getDueDate().toString(),
                            "daysLeft", ChronoUnit.DAYS.between(today, l.getDueDate()),
                            "overdue", l.isOverdue(today),
                            "fineSoFar", l.fineOn(today));
                })
                .collect(Collectors.toList());
    }

    private Map<String, Object> stats() {
        LocalDate today = LocalDate.now();
        long total = library.getAllItems().size();
        long available = library.availableItems().size();

        Map<String, Object> byGenre = new java.util.LinkedHashMap<>();
        library.booksPerGenre().forEach((g, n) -> byGenre.put(g.getLabel(), n));

        return Json.obj(
                "totalItems", total,
                "available", available,
                "onLoan", total - available,
                "members", library.getAllMembers().size(),
                "overdue", library.overdueLoans(today).size(),
                "finesDue", library.getActiveLoans().stream().mapToLong(l -> l.fineOn(today)).sum(),
                "byType", library.countByType(),
                "byGenre", byGenre);
    }

    private List<Object> genres() {
        List<Object> out = new ArrayList<>();
        for (Genre g : Genre.values()) out.add(Json.obj("value", g.name(), "label", g.getLabel()));
        return out;
    }

    // ---------- changing ----------

    private Object addItem(Map<String, String> f) throws LibraryException {
        String type = f.getOrDefault("type", "BOOK");
        String title = required(f, "title");
        int year = Integer.parseInt(required(f, "year"));
        if (year < 1000 || year > LocalDate.now().getYear() + 1) {
            throw new IllegalArgumentException("Year looks wrong: " + year);
        }

        LibraryItem item;
        if (type.equals("MAGAZINE")) {
            int issue = Integer.parseInt(required(f, "issue"));
            if (issue < 1) throw new IllegalArgumentException("Issue number must be positive");
            item = new Magazine(library.nextItemId(), title, year, issue);
        } else {
            item = new Book(library.nextItemId(), title, required(f, "author"), year,
                    Genre.from(f.getOrDefault("genre", "OTHER")));
        }
        library.addItem(item);
        return itemJson(item);
    }

    private Object addMember(Map<String, String> f) throws LibraryException {
        Member m = new Member(library.nextMemberId(), required(f, "name"));
        library.registerMember(m);
        return Json.obj("id", m.getId(), "name", m.getName());
    }

    private Object borrow(Map<String, String> f) throws LibraryException {
        Loan loan = library.borrowItem(required(f, "itemId"), required(f, "memberId"), LocalDate.now());
        return Json.obj("dueDate", loan.getDueDate().toString());
    }

    private Object giveBack(Map<String, String> f) throws LibraryException {
        long fine = library.returnItem(required(f, "itemId"), LocalDate.now());
        return Json.obj("fine", fine);
    }

    // ---------- helpers ----------

    private String memberName(String id) {
        try { return library.findMember(id).getName(); }
        catch (ItemNotFoundException e) { return id; }
    }

    private static String required(Map<String, String> f, String key) {
        String v = f.get(key);
        if (v == null || v.trim().isEmpty()) {
            throw new IllegalArgumentException(key.substring(0, 1).toUpperCase() + key.substring(1) + " is required");
        }
        return v.trim();
    }

    private void save() {
        try {
            storage.save(library);
        } catch (IOException e) {
            System.out.println("Warning: could not save data: " + e.getMessage());
        }
    }

    private static String readBody(HttpExchange ex) throws IOException {
        try (InputStream in = ex.getRequestBody()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static Map<String, String> parseForm(String raw) {
        Map<String, String> map = new HashMap<>();
        if (raw == null || raw.isEmpty()) return map;
        for (String pair : raw.split("&")) {
            int eq = pair.indexOf('=');
            String key = eq < 0 ? pair : pair.substring(0, eq);
            String val = eq < 0 ? "" : pair.substring(eq + 1);
            map.put(URLDecoder.decode(key, StandardCharsets.UTF_8),
                    URLDecoder.decode(val, StandardCharsets.UTF_8));
        }
        return map;
    }

    private static void send(HttpExchange ex, int status, Object body) throws IOException {
        byte[] bytes = Json.write(body).getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
    }
}
