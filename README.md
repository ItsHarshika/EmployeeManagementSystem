# Employee Management System (Java Swing + SQLite)

## Run
Needs JDK 17+. Windows: `run.bat`. Linux/macOS: `sh run.sh`.
The first run needs internet to download the SQLite JDBC driver into `lib/`.
Login: `admin` / `admin123` (change it from the app).

## Features
Login with hashed password, add/edit/view/delete employees, search and department filter,
sortable table, four employee types with their own pay rules, payroll report, CSV export.

Also: attendance, leave requests with approval (18 days a year), monthly payslips with loss of pay,
and an employee portal (username = employee ID, first password = phone number).
Extra tables: `attendance`, `leaves`, `payslips`.

## Architecture
`MainFrame -> EmployeeService -> EmployeeRepository -> JdbcEmployeeRepository -> data/ems.db`

## Database
- `employees(id PK, type, name, email UNIQUE, phone, department, join_date, pay1, pay2, pay3)`
- `users(username PK, salt, hash)`

| type | pay1 | pay2 | pay3 |
|---|---|---|---|
| FULL_TIME | base salary | - | - |
| PART_TIME | hourly rate | hours | - |
| INTERN | stipend | - | - |
| MANAGER | base salary | bonus | team size |

## OOP concepts
Abstraction (`Employee`, `Payable`, `EmployeeRepository`), inheritance
(`Manager -> FullTimeEmployee -> Employee`), polymorphism (`calculateSalary()`),
encapsulation (validated setters).

The older console UI, file repository and `EmsTests` are still in `src/`.
The tests cover the model and service using file storage, not the database or GUI.
