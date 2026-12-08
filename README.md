# 📚 Library Management API

# Tech Stack
* Java 21
* Spring Boot 4.2
* PostgreSQL 18
* Docker/Minikube
* Git
* CI/CD

# Features

### Book Management
* Add Book Record
* Update Book Record
* Delete Book Record
* View All Books Record
* Search books by title, author, or ISBN

### Member Management
* Add Member Record
* Update Member Record
* Delete Member Record
* View All Member
* Search Member by ID or Email

### Borrow Book
* Add Borrow Book Record
* Return Borrow Book Record
* Search Borrow Record By ID
* Search Borrow Record By Status
* View Borrow Record Overdue

# Database Structure

### Books 

| Column           | Type           | Description                |
| ---------------- | -------------- | -------------------------- |
| id               | bigserial PK   | Auto-generated             |
| title            | varchar        | Book title                 |
| author           | varchar        | Author name                |
| isbn             | varchar unique | Unique book identifier     |
| total_copies     | int            | Total copies in library    |
| available_copies | int            | Currently available copies |
| active           | boolean        | Book Exist                 |

### Members

| Column    | Type           | Description |
| --------- | -------------- | ----------- |
| id        | bigserial PK   |             |
| name      | varchar        |             |
| email     | varchar unique |             |
| active    | boolean        |             |

### Borrow Records

| Column      | Type           | Description        |
| ----------- | -------------- | ------------------ |
| id          | bigserial PK   |                    |
| member_id   | FK → members   |                    |
| book_id     | FK → books     |                    |
| borrow_date | date           |                    |
| due_date    | date           |                    |
| return_date | date nullable  |                    |
| status      | varchar        | BORROWED, RETURNED |

# How to Start
* .\gradlew clean bootWar
* docker compose up --build -d
* docker compose logs -f library-api
