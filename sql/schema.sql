-- Shelfwise database schema (MySQL 8+)
-- The app creates these tables by itself on first start; this file is here
-- so the structure is easy to read and can be run by hand if needed.

CREATE DATABASE IF NOT EXISTS shelfwise;
USE shelfwise;

CREATE TABLE IF NOT EXISTS members (
    id   VARCHAR(10)  PRIMARY KEY,
    name VARCHAR(100) NOT NULL
);

CREATE TABLE IF NOT EXISTS items (
    id             VARCHAR(10)  PRIMARY KEY,
    type           VARCHAR(10)  NOT NULL,          -- BOOK or MAGAZINE
    title          VARCHAR(200) NOT NULL,
    author         VARCHAR(100),                   -- books only
    published_year INT          NOT NULL,
    genre          VARCHAR(20),                    -- books only
    issue_number   INT,                            -- magazines only
    CHECK (type IN ('BOOK', 'MAGAZINE'))
);

CREATE TABLE IF NOT EXISTS loans (
    item_id     VARCHAR(10) PRIMARY KEY,           -- an item can only be lent once at a time
    member_id   VARCHAR(10) NOT NULL,
    borrow_date DATE        NOT NULL,
    due_date    DATE        NOT NULL,
    FOREIGN KEY (item_id)   REFERENCES items(id),
    FOREIGN KEY (member_id) REFERENCES members(id)
);
