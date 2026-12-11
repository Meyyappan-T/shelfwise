# Shelfwise – Library Management System

Shelfwise is a library desk app written in core Java. It runs in the browser using the HTTP server that comes with the JDK, so there are no frameworks, no Maven, and no external libraries. A console version of the same system is included too.

![Catalogue screen](docs/catalogue.png)

## Features

- **Catalogue**: add books and magazines, search by title, author or id, filter by status or type, and remove items
- **Lending**: lend an item to a member and return it; books are due in 14 days, magazines in 7
- **Fines**: ₹5 for each day late, worked out automatically on return
- **Members**: register and remove members; each member can hold at most 3 items
- **Loans view**: every active loan with days left, and overdue loans highlighted along with the fine so far
- **Reports**: collection totals, books by genre, shelf status and pending fines
- **Saved data**: everything is written to CSV files in `data/` and loaded again on the next start
- Works on phones as well as desktops

![Reports screen](docs/reports.png)

## Java concepts used

| Concept | Where |
|---|---|
| Classes, objects, constructors | `Book`, `Magazine`, `Member`, `Loan` |
| Encapsulation | Private fields with getters; `Member.getBorrowedItemIds()` returns a read-only list |
| Inheritance | `Book` and `Magazine` extend `LibraryItem` |
| Abstraction | `LibraryItem` is an abstract class |
| Interfaces | `Borrowable`, `Comparable<LibraryItem>`, `HttpHandler` |
| Polymorphism | `getLoanDays()`, `getType()`, `toCsv()` behave differently per subtype |
| Static members | `Member.MAX_BORROW_LIMIT`, `Loan.FINE_PER_DAY` |
| Enums | `Genre` |
| Custom exceptions | `LibraryException`, `ItemNotFoundException`, `ItemNotAvailableException`, `BorrowLimitExceededException` |
| Exception handling | try/catch, multi-catch, try-with-resources, mapping exceptions to HTTP status codes |
| Collections | `LinkedHashMap`, `ArrayList`, `Collections.unmodifiableList` |
| Streams and lambdas | Search, filters, sorting, `groupingBy` reports |
| Date and time API | `LocalDate` and `ChronoUnit` for due dates and fines |
| File I/O | `FileStorage` with `BufferedReader` and `BufferedWriter` |
| String handling | A hand-written CSV parser (`Csv`) and JSON writer (`Json`) |
| Networking | `com.sun.net.httpserver.HttpServer` with a small REST API |
| Synchronization | API calls lock the shared `LibraryService` |

## Project structure

```
src/com/library/
├── Main.java                    console version
├── model/                       LibraryItem, Book, Magazine, Member, Loan, Genre, Borrowable
├── service/LibraryService.java  the library rules
├── exception/                   custom exceptions
├── util/                        FileStorage, Csv, SampleData
└── web/                         WebApp (server), ApiHandler (REST API), StaticHandler, Json
web/                             index.html, style.css, app.js, logo.svg
test/com/library/                LibraryServiceTest
```

## Running it

You need Java 11 or newer. Run these commands from the project folder.

**Compile**

```bash
javac -d out $(find src -name "*.java")
```

On Windows PowerShell:

```powershell
javac -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
```

**Start the web app**

```bash
java -cp out com.library.web.WebApp
```

Then open http://localhost:8080 in your browser. To use another port: `java -cp out com.library.web.WebApp 9090`.

**Or use the console version**

```bash
java -cp out com.library.Main
```

The first start fills the library with some sample books and members. To start over, delete the `data` folder.

## REST API

| Method | Path | Body / query |
|---|---|---|
| GET | `/api/items` | `q`, `show` = all, available, loaned, BOOK, MAGAZINE |
| POST | `/api/items` | `type`, `title`, `author`, `year`, `genre`, `issue` |
| DELETE | `/api/items/{id}` | |
| GET | `/api/members` | |
| POST | `/api/members` | `name` |
| DELETE | `/api/members/{id}` | |
| GET | `/api/loans` | |
| POST | `/api/borrow` | `itemId`, `memberId` |
| POST | `/api/return` | `itemId` |
| GET | `/api/stats` | |

Errors come back as `{"error": "message"}` with status 400 or 404.

## Tests

```bash
javac -d out $(find src test -name "*.java")
java -cp out com.library.LibraryServiceTest
```

## Ideas for later

- Move storage to MySQL with JDBC
- Add librarian login
- Email reminders before the due date
- Switch the tests to JUnit 5 and build with Maven
