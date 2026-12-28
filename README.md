# Campus Cleanliness Management System (V2)

A web-based campus cleanliness management system for managing cleaning staff, task allocation, attendance, complaints, photo verification and notifications.

## 1. Technologies Used

- **Backend:** Java, Spring Boot, Maven
- **Frontend:** React, Vite
- **Database:** MySQL
- **Authentication:** JWT

## 2. Prerequisites

Install the following before running the project:

- Java (compatible with the project configuration)
- IntelliJ IDEA
- MySQL Server
- Node.js and npm

## 3. Project Setup and Execution

### Backend Setup

1. Open the `backend` folder in IntelliJ IDEA.
2. Configure the required environment variables:
    - `DB_URL`
    - `DB_USERNAME`
    - `DB_PASSWORD`
    - `JWT_SECRET`
3. Run `App.java`.
4. The application uses the MySQL database `cleandb2` and creates it automatically if it does not exist.

**Important:** The `.env.example` file documents the required variables. Spring Boot does not automatically load this file. Configure the variables through IntelliJ Run Configuration or your system environment.

The previous database `cleandb` is not modified by this configuration.

### Frontend Setup

Open a terminal in the `frontend` directory and execute:

```bash
npm install
npm run dev
```

Open the application at:

http://localhost:5173

## 4. Demo Login Accounts

The system includes seeded demo accounts for testing.

- **Admin:** `admin@college.edu`
- **Supervisors:** `sup.b1f0@college.edu` through `sup.b3f3@college.edu` (12 accounts, one per block-floor zone).
- **Staff:** `staff1@college.edu` through `staff6@college.edu`
- **Students/Teachers:** Register through the Sign Up option.

Demo passwords are configured in the application's seed data.

**Security:** Change demo passwords and remove or disable demo accounts before real-world deployment. Never publish real credentials.

## 5. Main Features

- Admin dashboard and campus management.
- Block- and floor-wise supervisor allocation.
- Supervisor and staff attendance management.
- Cleaning task scheduling and automatic assignment.
- Staff task tracking.
- Before-and-after cleaning photo uploads.
- Student and teacher complaint registration.
- Supervisor complaint assignment based on location.
- Admin verification and remarks.
- In-app notifications and email notifications.

## 6. How to Test the System

1. Log in as Admin and mark supervisors as Present through the supervisor attendance section.
2. Log in as a Supervisor and mark staff attendance.
3. Open Tasks, select a finish-by time and use Auto-assign.
4. Log in as Staff to view assigned tasks and upload before-and-after photographs.
5. Use the notification bell to view notifications.
6. Log in as a Student/Teacher and register a complaint through the complaint page.
7. Verify that the complaint is assigned to the supervisor responsible for its floor.

## 7. Email Notifications

Email notifications are optional and disabled by default.

To enable email notifications:

1. Set `MAIL_ENABLED=true` in the backend environment.
2. Configure `MAIL_USERNAME`, `MAIL_PASSWORD` and `MAIL_FROM`.
3. Use a Gmail App Password if Gmail SMTP is used.
4. Ensure users have valid email addresses.
5. Test the configuration through Admin → People → Send test email.

Supported notification types are configured through `app.mail.types` in `application.properties`.

The system supports notifications for:
- Complaint registration.
- Work plans and task assignments.
- Deadline reminders.
- Overdue tasks.
- Redo requests.
- Complaint status updates.

## 8. Project Configuration

The following environment variables are used:

| Variable | Purpose |
|---|---|
| `DB_URL` | MySQL database connection URL |
| `DB_USERNAME` | Database username |
| `DB_PASSWORD` | Database password |
| `JWT_SECRET` | JWT signing secret |
| `APP_BASE_URL` | Frontend base URL |
| `APP_CORS_ORIGIN` | Allowed frontend origin |
| `MAIL_ENABLED` | Enable or disable email |
| `MAIL_FROM` | Sender email address |
| `MAIL_USERNAME` | SMTP username |
| `MAIL_PASSWORD` | SMTP password or app password |

Refer to `.env.example` for sample configuration values.

## 9. Additional Notes

- The campus layout is initialized through seed data in `App.java`.
- Ground-floor areas are divided across the three blocks.
- Notifications are stored in the database and polled every 15 seconds.
- The break between tasks is configured through `app.break.minutes` (currently 10 minutes).
- Uploaded photographs are stored in the configured upload directory.

## 10. Security and Deployment

- Do not commit actual passwords, JWT secrets or email credentials.
- Do not upload personal or confidential photographs.
- Keep environment files containing real credentials outside version control.
- Configure appropriate production URLs, CORS settings and database credentials before deployment.

---

**Project:** Campus Cleanliness Management System
**Version:** 2.0