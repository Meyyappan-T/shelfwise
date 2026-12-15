-- Handy queries for looking at the Shelfwise data in MySQL.
USE shelfwise;

-- 1. Everything currently lent out, with who has it
SELECT i.title, m.name AS borrower, l.borrow_date, l.due_date
FROM loans l
JOIN items i   ON i.id = l.item_id
JOIN members m ON m.id = l.member_id
ORDER BY l.due_date;

-- 2. Overdue loans and the fine so far (Rs 5 per day)
SELECT i.title, m.name, l.due_date,
       DATEDIFF(CURDATE(), l.due_date)     AS days_late,
       DATEDIFF(CURDATE(), l.due_date) * 5 AS fine
FROM loans l
JOIN items i   ON i.id = l.item_id
JOIN members m ON m.id = l.member_id
WHERE l.due_date < CURDATE();

-- 3. How many items each member has (including members with none)
SELECT m.id, m.name, COUNT(l.item_id) AS items_borrowed
FROM members m
LEFT JOIN loans l ON l.member_id = m.id
GROUP BY m.id, m.name
ORDER BY items_borrowed DESC;

-- 4. Books per genre
SELECT genre, COUNT(*) AS books
FROM items
WHERE type = 'BOOK'
GROUP BY genre
ORDER BY books DESC;

-- 5. Items that are on the shelf right now
SELECT id, title, type
FROM items
WHERE id NOT IN (SELECT item_id FROM loans)
ORDER BY title;
