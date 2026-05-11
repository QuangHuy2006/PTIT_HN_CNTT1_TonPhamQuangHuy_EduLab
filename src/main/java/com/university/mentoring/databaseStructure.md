# DATABASE SCHEMA - Mentoring Platform

## 1. Bảng `users`

| Column | Type | Constraint |
|--------|------|------------|
| user_id | INT | PRIMARY KEY, AUTO_INCREMENT |
| username | VARCHAR(50) | NOT NULL, UNIQUE |
| password_hashed | VARCHAR(255) | NOT NULL |
| role | ENUM | NOT NULL (STUDENT, LECTURER, ADMIN) |
| created_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |
| updated_at | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP |

## 2. Bảng `user_profiles`

| Column | Type | Constraint |
|--------|------|------------|
| profile_id | INT | PRIMARY KEY, AUTO_INCREMENT |
| user_id | INT | FOREIGN KEY → users(user_id), UNIQUE |
| full_name | VARCHAR(100) | NOT NULL |
| email | VARCHAR(100) | UNIQUE |
| phone | VARCHAR(20) | |
| date_of_birth | DATE | |
| address | TEXT | |

## 3. Bảng `departments`

| Column | Type | Constraint |
|--------|------|------------|
| dept_id | INT | PRIMARY KEY, AUTO_INCREMENT |
| dept_name | VARCHAR(100) | NOT NULL, UNIQUE |
| description | TEXT | |

## 4. Bảng `lecturers`

| Column | Type | Constraint |
|--------|------|------------|
| lecturer_id | INT | PRIMARY KEY, AUTO_INCREMENT |
| user_id | INT | FOREIGN KEY → users(user_id), UNIQUE |
| dept_id | INT | FOREIGN KEY → departments(dept_id) |
| office_hours | VARCHAR(255) | |
| specialization | VARCHAR(255) | |

## 5. Bảng `equipments`

| Column | Type | Constraint |
|--------|------|------------|
| equipment_id | INT | PRIMARY KEY, AUTO_INCREMENT |
| name | VARCHAR(200) | NOT NULL |
| description | TEXT | |
| total_quantity | INT | NOT NULL DEFAULT 0 |
| available_quantity | INT | NOT NULL DEFAULT 0 |
| location | VARCHAR(100) | |

## 6. Bảng `mentoring_sessions`

| Column | Type | Constraint |
|--------|------|------------|
| session_id | INT | PRIMARY KEY, AUTO_INCREMENT |
| student_id | INT | FOREIGN KEY → users(user_id) |
| lecturer_id | INT | FOREIGN KEY → lecturers(lecturer_id) |
| session_date | DATE | NOT NULL |
| start_time | TIME | NOT NULL |
| end_time | TIME | NOT NULL |
| status | ENUM | DEFAULT 'SCHEDULED' (SCHEDULED, COMPLETED, CANCELLED) |
| topic | TEXT | |
| UNIQUE KEY | | (lecturer_id, session_date, start_time) |

## 7. Bảng `academic_evaluations`

| Column | Type | Constraint |
|--------|------|------------|
| evaluation_id | INT | PRIMARY KEY, AUTO_INCREMENT |
| session_id | INT | FOREIGN KEY → mentoring_sessions(session_id), UNIQUE |
| evaluation_date | DATE | DEFAULT CURRENT_DATE |
| notes | TEXT | |
| rating | INT | CHECK (1-5) |

## 8. Bảng `borrowing_records`

| Column | Type | Constraint |
|--------|------|------------|
| borrow_id | INT | PRIMARY KEY, AUTO_INCREMENT |
| session_id | INT | FOREIGN KEY → mentoring_sessions(session_id) |
| borrow_date | DATETIME | DEFAULT CURRENT_TIMESTAMP |
| returned_date | DATETIME | |
| status | ENUM | DEFAULT 'BORROWED' (BORROWED, RETURNED, LATE, LOST) |
| issued_by | INT | FOREIGN KEY → users(user_id) |

## 9. Bảng `borrowing_details`

| Column | Type | Constraint |
|--------|------|------------|
| detail_id | INT | PRIMARY KEY, AUTO_INCREMENT |
| borrow_id | INT | FOREIGN KEY → borrowing_records(borrow_id) |
| equipment_id | INT | FOREIGN KEY → equipments(equipment_id) |
| quantity | INT | CHECK (quantity > 0) |
| returned_quantity | INT | DEFAULT 0 |
| UNIQUE KEY | | (borrow_id, equipment_id) |