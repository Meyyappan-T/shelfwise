# Shelfwise – Library Management System

Shelfwise is a library desk app written in core Java. It runs in the browser using the HTTP server that comes with the JDK, so there are no frameworks, no Maven, and no external libraries. Data is stored in **MySQL** through JDBC, with CSV files as a fallback when no database is set up. A console version of the same system is included too.

![Catalogue screen](docs/catalogue.png)

## Features

- **Catalogue**: add books and magazines, search by title, author or id, filter by status or type, and remove items
- **Lending**: lend an item to a member and return it; books are due in 14 days, magazines in 7
- **Fines**: ₹5 for each day late, worked out automatically on return
- **Members**: register and remove members; each member can hold at most 3 items
- **Loans view**: every active loan with days left, and overdue loans highlighted along with the fine so far
- **Reports**: collection totals, books by genre, shelf status and pending fines
- **Saved data**: stored in a MySQL database (or CSV files in `data/` if MySQL isn't configured) and loaded again on the next start
- Works on phones as well as desktops

![Reports screen](docs/reports.png)

## Java concepts used

| Concept | Where |
|---|---|
| Classes, objects, constructors | `Book`, `Magazine`, `Member`, `Loan` |
| Encapsulation | Private fields with getters; `Member.getBorrowedItemIds()` returns a read-only list |
| Inheritance | `Book` and `Magazine` extend `LibraryItem` |
| Abstraction | `LibraryItem` is an abstract class |
| Interfaces | `Borrowable`, `Storage`, `Comparable<LibraryItem>`, `HttpHandler` |
| Polymorphism | `getLoanDays()`, `getType()`, `toCsv()` behave differently per subtype |
| Static members | `Member.MAX_BORROW_LIMIT`, `Loan.FINE_PER_DAY` |
| Enums | `Genre` |
| Custom exceptions | `LibraryException`, `ItemNotFoundException`, `ItemNotAvailableException`, `BorrowLimitExceededException` |
| Exception handling | try/catch, multi-catch, try-with-resources, mapping exceptions to HTTP status codes |
| Collections | `LinkedHashMap`, `ArrayList`, `Collections.unmodifiableList` |
| Streams and lambdas | Search, filters, sorting, `groupingBy` reports |
| Date and time API | `LocalDate` and `ChronoUnit` for due dates and fines |
| JDBC and SQL | `DatabaseStorage`: `PreparedStatement`, batch inserts, transactions with commit and rollback, `ResultSet` mapping |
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
├── util/                        Storage, DatabaseStorage, FileStorage, StorageFactory, Csv, SampleData
└── web/                         WebApp (server), ApiHandler (REST API), StaticHandler, Json
web/                             index.html, style.css, app.js, logo.svg
sql/                             schema.sql (tables), queries.sql (report queries)
lib/                             MySQL JDBC driver goes here
test/com/library/                LibraryServiceTest
```

## Running it

You need Java 11 or newer.

### Quick start (CSV storage)

Windows:
```
run.bat
```
Linux / Mac:
```
./run.sh
```
Then open http://localhost:8080. With no database configured, data goes into CSV files in `data/`.

### Using MySQL

1. Install MySQL Server 8 or newer and note your root password.
2. Download the JDBC driver from https://dev.mysql.com/downloads/connector/j/ (choose **Platform Independent**, ZIP). Copy the `mysql-connector-j-x.x.x.jar` file into the `lib` folder.
3. Copy `db.properties.example` to `db.properties` and put your password in it. This file is in `.gitignore`, so it never gets uploaded.
4. Start the app with `run.bat` or `./run.sh`. You should see:
   ```
   Data is stored in: MySQL database (jdbc:mysql://localhost:3306/shelfwise)
   ```

The `shelfwise` database and its tables are created automatically on the first start. The table design is in `sql/schema.sql`, and `sql/queries.sql` has report queries (overdue fines, loans per member, books per genre) you can run in MySQL Workbench or the `mysql` command line.

If the database can't be reached, the app says why and carries on with CSV files.

### Console version

```
java -cp "out;lib/*" com.library.Main      (Windows)
java -cp "out:lib/*" com.library.Main      (Linux / Mac)
```

## Deploying on AWS EC2

The app runs on a free-tier EC2 instance with nothing but Java and Git installed.

1. Launch an **Amazon Linux 2023** instance (t2.micro or t3.micro). In the security group, allow **SSH (22)** and add a **Custom TCP rule for port 8080** from anywhere.
2. Connect with **EC2 Instance Connect** and run:
   ```bash
   sudo dnf install -y java-21-amazon-corretto-devel git
   git clone https://github.com/Meyyappan-T/shelfwise.git
   cd shelfwise
   chmod +x run.sh
   nohup ./run.sh 8080 0.0.0.0 > app.log 2>&1 &
   ```
3. Open `http://<instance-public-IP>:8080` in a browser.

The second argument `0.0.0.0` makes the server accept connections from outside the machine; on your own PC the default (`localhost`) keeps it private. To stop the app, run `pkill -f WebApp`. Stop the instance from the EC2 console when you're not using it.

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

- Save each change as a single SQL update instead of rewriting the tables
- Add librarian login
- Email reminders before the due date
- Switch the tests to JUnit 5 and build with Maven
