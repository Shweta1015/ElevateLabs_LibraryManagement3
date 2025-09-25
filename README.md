# 📚 Library Management System (OOP - Java)

## Overview
This project is a **mini Library Management System** implemented in Java using **Object-Oriented Programming (OOP)** principles.  
It manages **books, users, and loans**, allowing users to **issue and return books** with due dates.

## Features
- **Book Management**
  - Add new books (ISBN, title, author, copies).
  - Track available vs total copies.
- **User Management**
  - Register users with unique IDs, names, and emails.
- **Loan Management**
  - Issue books with a default 14-day loan period.
  - Return books and update availability.
  - Restrict issuing when:
    - No copies are available.
    - User reaches max loan limit.
- **Search**
  - Search books by ISBN, title, or author.
- **Reports**
  - Print all books in catalog.
  - Print registered users.
  - Print active loans with issue/due dates.

## Classes
- `Book` → Represents a book in the library.
- `User` → Represents a library user.
- `LoanRecord` → Stores issued book details with due date.
- `Library` → Core class managing books, users, and loans.
- `LibraryManagementSystem` → Main class (demo runner).

## Example Workflow
1. Add books to the catalog.
2. Register users in the system.
3. Issue books to users (availability is checked).
4. Return books to increase available copies.
5. Search books by title, author, or ISBN.
6. View reports of books, users, and active loans.


