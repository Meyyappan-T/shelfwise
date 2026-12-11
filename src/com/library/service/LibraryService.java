package com.library.service;

import com.library.exception.BorrowLimitExceededException;
import com.library.exception.ItemNotAvailableException;
import com.library.exception.ItemNotFoundException;
import com.library.exception.LibraryException;
import com.library.model.Book;
import com.library.model.Genre;
import com.library.model.LibraryItem;
import com.library.model.Loan;
import com.library.model.Member;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * All the library rules live here, separate from the menu (separation of concerns).
 * Demonstrates: collections (Map, List), streams and lambdas, exception handling.
 */
public class LibraryService {

    private final Map<String, LibraryItem> items = new LinkedHashMap<>();
    private final Map<String, Member> members = new LinkedHashMap<>();
    private final Map<String, Loan> activeLoans = new LinkedHashMap<>();   // key = itemId

    // ---------- adding ----------

    public void addItem(LibraryItem item) throws LibraryException {
        if (items.containsKey(item.getId())) {
            throw new LibraryException("An item with id " + item.getId() + " already exists");
        }
        items.put(item.getId(), item);
    }

    public void registerMember(Member member) throws LibraryException {
        if (members.containsKey(member.getId())) {
            throw new LibraryException("A member with id " + member.getId() + " already exists");
        }
        members.put(member.getId(), member);
    }

    // ---------- borrowing ----------

    public Loan borrowItem(String itemId, String memberId, LocalDate today) throws LibraryException {
        LibraryItem item = findItem(itemId);
        Member member = findMember(memberId);

        if (!item.isAvailable()) throw new ItemNotAvailableException(itemId);
        if (!member.canBorrow()) throw new BorrowLimitExceededException(memberId, Member.MAX_BORROW_LIMIT);

        item.borrow(memberId);
        member.addBorrowed(itemId);
        Loan loan = new Loan(itemId, memberId, today, today.plusDays(item.getLoanDays()));
        activeLoans.put(itemId, loan);
        return loan;
    }

    /** Returns the fine to pay (0 if on time). */
    public long returnItem(String itemId, LocalDate today) throws LibraryException {
        LibraryItem item = findItem(itemId);
        Loan loan = activeLoans.remove(itemId);
        if (loan == null) throw new LibraryException("Item " + itemId + " is not borrowed");

        item.giveBack();
        Member member = members.get(loan.getMemberId());
        if (member != null) member.removeBorrowed(itemId);
        return loan.fineOn(today);
    }

    // ---------- lookups ----------

    public LibraryItem findItem(String id) throws ItemNotFoundException {
        LibraryItem item = items.get(id);
        if (item == null) throw new ItemNotFoundException("Item", id);
        return item;
    }

    public Member findMember(String id) throws ItemNotFoundException {
        Member m = members.get(id);
        if (m == null) throw new ItemNotFoundException("Member", id);
        return m;
    }

    public List<LibraryItem> searchByTitle(String keyword) {
        String k = keyword.toLowerCase();
        return items.values().stream()
                .filter(i -> i.getTitle().toLowerCase().contains(k))
                .sorted()                                  // uses compareTo (by title)
                .collect(Collectors.toList());
    }

    public List<Book> booksByAuthor(String author) {
        return items.values().stream()
                .filter(i -> i instanceof Book)
                .map(i -> (Book) i)
                .filter(b -> b.getAuthor().equalsIgnoreCase(author.trim()))
                .collect(Collectors.toList());
    }

    public List<LibraryItem> availableItems() {
        return items.values().stream()
                .filter(LibraryItem::isAvailable)
                .sorted(Comparator.comparing(LibraryItem::getTitle, String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    public List<Loan> overdueLoans(LocalDate today) {
        return activeLoans.values().stream()
                .filter(l -> l.isOverdue(today))
                .sorted(Comparator.comparing(Loan::getDueDate))
                .collect(Collectors.toList());
    }

    // ---------- reports ----------

    public Map<String, Long> countByType() {
        return items.values().stream()
                .collect(Collectors.groupingBy(LibraryItem::getType, Collectors.counting()));
    }

    public Map<Genre, Long> booksPerGenre() {
        return items.values().stream()
                .filter(i -> i instanceof Book)
                .collect(Collectors.groupingBy(i -> ((Book) i).getGenre(), Collectors.counting()));
    }

    // ---------- removing ----------

    public void removeItem(String id) throws LibraryException {
        LibraryItem item = findItem(id);
        if (!item.isAvailable()) {
            throw new LibraryException("\"" + item.getTitle() + "\" is out on loan and can't be removed");
        }
        items.remove(id);
    }

    public void removeMember(String id) throws LibraryException {
        Member m = findMember(id);
        if (!m.getBorrowedItemIds().isEmpty()) {
            throw new LibraryException(m.getName() + " still has items to return");
        }
        members.remove(id);
    }

    // ---------- ids ----------

    public String nextItemId()   { return nextId("I", items.keySet()); }
    public String nextMemberId() { return nextId("M", members.keySet()); }

    /** Finds the highest number used so far, so ids never repeat after a delete. */
    private static String nextId(String prefix, Collection<String> ids) {
        int max = 0;
        for (String id : ids) {
            if (!id.startsWith(prefix)) continue;
            try {
                max = Math.max(max, Integer.parseInt(id.substring(prefix.length())));
            } catch (NumberFormatException ignored) {
                // id not in the usual format, skip it
            }
        }
        return String.format("%s%03d", prefix, max + 1);
    }

    public Loan getLoan(String itemId) { return activeLoans.get(itemId); }

    // ---------- raw access (for listing and saving) ----------

    public Collection<LibraryItem> getAllItems() { return new ArrayList<>(items.values()); }
    public Collection<Member> getAllMembers()    { return new ArrayList<>(members.values()); }
    public Collection<Loan> getActiveLoans()     { return new ArrayList<>(activeLoans.values()); }

    /** Used when loading saved data: re-applies a loan without date checks. */
    public void restoreLoan(Loan loan) throws LibraryException {
        LibraryItem item = findItem(loan.getItemId());
        Member member = findMember(loan.getMemberId());
        item.borrow(member.getId());
        member.addBorrowed(item.getId());
        activeLoans.put(item.getId(), loan);
    }
}
