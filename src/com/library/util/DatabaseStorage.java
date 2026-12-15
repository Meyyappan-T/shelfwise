package com.library.util;

import com.library.exception.LibraryException;
import com.library.model.Book;
import com.library.model.Genre;
import com.library.model.LibraryItem;
import com.library.model.Loan;
import com.library.model.Magazine;
import com.library.model.Member;
import com.library.service.LibraryService;

import java.io.IOException;
import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;

/**
 * Keeps the library in a MySQL database using plain JDBC.
 *
 * Saving runs inside one transaction: the old rows are cleared and the current
 * state is written back with batched inserts, so the tables are never left half-updated.
 */
public class DatabaseStorage implements Storage {

    private static final String[] CREATE_TABLES = {
        "CREATE TABLE IF NOT EXISTS members ("
            + " id   VARCHAR(10)  PRIMARY KEY,"
            + " name VARCHAR(100) NOT NULL)",

        "CREATE TABLE IF NOT EXISTS items ("
            + " id             VARCHAR(10)  PRIMARY KEY,"
            + " type           VARCHAR(10)  NOT NULL,"
            + " title          VARCHAR(200) NOT NULL,"
            + " author         VARCHAR(100),"
            + " published_year INT          NOT NULL,"
            + " genre          VARCHAR(20),"
            + " issue_number   INT,"
            + " CHECK (type IN ('BOOK', 'MAGAZINE')))",

        "CREATE TABLE IF NOT EXISTS loans ("
            + " item_id     VARCHAR(10) PRIMARY KEY,"
            + " member_id   VARCHAR(10) NOT NULL,"
            + " borrow_date DATE        NOT NULL,"
            + " due_date    DATE        NOT NULL,"
            + " FOREIGN KEY (item_id)   REFERENCES items(id),"
            + " FOREIGN KEY (member_id) REFERENCES members(id))"
    };

    private final String url;
    private final String user;
    private final String password;

    public DatabaseStorage(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    /** Connects once and creates the tables if they aren't there yet. */
    public void init() throws IOException {
        try (Connection con = connect(); Statement st = con.createStatement()) {
            for (String sql : CREATE_TABLES) {
                st.execute(sql);
            }
        } catch (SQLException e) {
            throw new IOException(e.getMessage(), e);
        }
    }

    @Override
    public boolean load(LibraryService library) throws IOException {
        try (Connection con = connect()) {
            if (countRows(con, "items") == 0 && countRows(con, "members") == 0) {
                return false;
            }
            loadItems(con, library);
            loadMembers(con, library);
            loadLoans(con, library);
            return true;
        } catch (SQLException e) {
            throw new IOException("Database error: " + e.getMessage(), e);
        }
    }

    private int countRows(Connection con, String table) throws SQLException {
        try (Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + table)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private void loadItems(Connection con, LibraryService library) throws SQLException {
        String sql = "SELECT id, type, title, author, published_year, genre, issue_number FROM items ORDER BY id";
        try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String id = rs.getString("id");
                String title = rs.getString("title");
                int year = rs.getInt("published_year");
                LibraryItem item;
                if ("MAGAZINE".equals(rs.getString("type"))) {
                    item = new Magazine(id, title, year, rs.getInt("issue_number"));
                } else {
                    item = new Book(id, title, rs.getString("author"), year, Genre.from(rs.getString("genre")));
                }
                try {
                    library.addItem(item);
                } catch (LibraryException e) {
                    System.out.println("Skipping item " + id + ": " + e.getMessage());
                }
            }
        }
    }

    private void loadMembers(Connection con, LibraryService library) throws SQLException {
        try (Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, name FROM members ORDER BY id")) {
            while (rs.next()) {
                try {
                    library.registerMember(new Member(rs.getString("id"), rs.getString("name")));
                } catch (LibraryException e) {
                    System.out.println("Skipping member: " + e.getMessage());
                }
            }
        }
    }

    private void loadLoans(Connection con, LibraryService library) throws SQLException {
        String sql = "SELECT item_id, member_id, borrow_date, due_date FROM loans";
        try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Loan loan = new Loan(rs.getString("item_id"), rs.getString("member_id"),
                        rs.getDate("borrow_date").toLocalDate(), rs.getDate("due_date").toLocalDate());
                try {
                    library.restoreLoan(loan);
                } catch (LibraryException e) {
                    System.out.println("Skipping loan: " + e.getMessage());
                }
            }
        }
    }

    @Override
    public void save(LibraryService library) throws IOException {
        try (Connection con = connect()) {
            con.setAutoCommit(false);
            try {
                clearTables(con);
                insertMembers(con, library);
                insertItems(con, library);
                insertLoans(con, library);
                con.commit();
            } catch (SQLException e) {
                con.rollback();          // leave the old data untouched
                throw e;
            }
        } catch (SQLException e) {
            throw new IOException("Database error: " + e.getMessage(), e);
        }
    }

    private void clearTables(Connection con) throws SQLException {
        // loans first, because they point at items and members
        try (Statement st = con.createStatement()) {
            st.executeUpdate("DELETE FROM loans");
            st.executeUpdate("DELETE FROM items");
            st.executeUpdate("DELETE FROM members");
        }
    }

    private void insertMembers(Connection con, LibraryService library) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("INSERT INTO members (id, name) VALUES (?, ?)")) {
            for (Member m : library.getAllMembers()) {
                ps.setString(1, m.getId());
                ps.setString(2, m.getName());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private void insertItems(Connection con, LibraryService library) throws SQLException {
        String sql = "INSERT INTO items (id, type, title, author, published_year, genre, issue_number)"
                   + " VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (LibraryItem item : library.getAllItems()) {
                ps.setString(1, item.getId());
                ps.setString(2, item.getType());
                ps.setString(3, item.getTitle());
                ps.setInt(5, item.getYear());
                if (item instanceof Book) {
                    Book b = (Book) item;
                    ps.setString(4, b.getAuthor());
                    ps.setString(6, b.getGenre().name());
                    ps.setNull(7, Types.INTEGER);
                } else {
                    ps.setNull(4, Types.VARCHAR);
                    ps.setNull(6, Types.VARCHAR);
                    ps.setInt(7, ((Magazine) item).getIssueNumber());
                }
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private void insertLoans(Connection con, LibraryService library) throws SQLException {
        String sql = "INSERT INTO loans (item_id, member_id, borrow_date, due_date) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (Loan l : library.getActiveLoans()) {
                ps.setString(1, l.getItemId());
                ps.setString(2, l.getMemberId());
                ps.setDate(3, Date.valueOf(l.getBorrowDate()));
                ps.setDate(4, Date.valueOf(l.getDueDate()));
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    @Override
    public String describe() {
        return "MySQL database (" + url.replaceAll("\\?.*$", "") + ")";
    }
}
