# CivicFix — Smart Public Complaint Portal

A modern full-stack web application built with **Java 21**, **Spring Boot 3.4.5**, **Spring Security**, **Spring Data JPA**, **MySQL**, **Thymeleaf**, **HTML**, **CSS**, and **JavaScript**.

---

## Features (3 Role-Based Portals)

### Citizen Portal (`/citizen/**`)
- Secure registration (BCrypt password hashing, always assigned `CITIZEN` role) and login/logout
- Submit complaints with category, location, description (live char counter), and optional drag-and-drop photo upload (max 5 MB, JPG/PNG/WEBP, UUID-renamed on disk)
- Unique tracking code per complaint (e.g. `CFX-2026-0001`) with click-to-copy
- Dashboard with animated KPI cards and quick tracking search
- Personal **My Complaints** page with search and status filters
- Visual 5-step horizontal progress stepper, photo viewer, and permanent **vertical status timeline** (ownership-protected)

### Department Officer Portal (`/officer/**`)
- Dedicated login per municipal department (e.g., *Traffic Control*, *Water Supply*)
- **Strict department isolation** — officers can ONLY view and update complaints assigned to their own department
- Department KPI dashboard, queue search/filter, 5-step stepper, and evidence photo viewer
- Update status (`Assigned`, `In Progress`, `Resolved`, `Rejected`) and post remarks logged straight to `complaint_history`

### Administrator Portal (`/admin/**`)
- Live command-center KPI dashboard (complaints by status, total citizens, active departments)
- **Department Management** (create, edit, soft activate/deactivate, quick **Queue** link)
- **Department Officers Management** (create officer accounts linked to departments, enable/disable access)
- **All Complaints** page with search + multi-filter (status, priority, department)
- Assign/reassign departments, update status & priority, and add remarks (automatically logged)
- **Reports & Analytics** with date-range and department filters, pure-CSS bar charts, and Excel-ready **CSV export** (formula-injection protected)

---

## Default Admin Account (Seeded Automatically)

On first startup, `DataInitializer` creates one default administrator and 6 starter departments if they do not exist:

- **Email:** `admin@civicfix.local`
- **Password:** `Admin@123`

*(Always override via `ADMIN_EMAIL` / `ADMIN_PASSWORD` environment variables before public deployment.)*

---

## Run Locally (Windows CMD)

1. Start **MySQL Server 8.0** on port `3306`.
2. Update credentials in `src/main/resources/application.properties` if needed (or set `DB_USERNAME` / `DB_PASSWORD`).
3. Run:
   ```cmd
   set JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot
   "C:\Users\DELL\.m2\wrapper\dists\apache-maven-3.10.2-bin\52rb6p36hsf7shr1q6d1tp6eph\apache-maven-3.10.2\bin\mvn.cmd" spring-boot:run
   ```
4. Open **http://localhost:8080**

### Run Unit Tests
```cmd
set JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot
"C:\Users\DELL\.m2\wrapper\dists\apache-maven-3.10.2-bin\52rb6p36hsf7shr1q6d1tp6eph\apache-maven-3.10.2\bin\mvn.cmd" test
```

---

## Free Cloud Deployment (Render + TiDB Cloud)

1. Push this project to a **GitHub** repository (`.gitignore` already skips `target/` and `uploads/`).
2. Create a free **TiDB Cloud Serverless** cluster (MySQL-compatible) and copy its host, port (`4000`), username, and password.
3. On **Render** (free tier), click **New + → Web Service** → connect your GitHub repo → choose **Docker** runtime.
4. Set these **Environment Variables** in Render:
   | Variable | Value |
   | :--- | :--- |
   | `DB_URL` | `jdbc:mysql://<HOST>:4000/<DB_NAME>?sslMode=VERIFY_IDENTITY&useSSL=true` |
   | `DB_USERNAME` | Your TiDB username |
   | `DB_PASSWORD` | Your TiDB password |
   | `ADMIN_EMAIL` | Your admin email (e.g. `admin@yourapp.com`) |
   | `ADMIN_PASSWORD` | Strong password (change from `Admin@123`!) |
   | `SHOW_SQL` | `false` |
5. Click **Create Web Service**. Tables and initial data are created automatically on first startup.

> **Note on free hosting:** Render free services sleep after ~15 min of inactivity (~30–60s wake-up) and reset local disk folders (`uploads/complaints/`) on restart. Open the link 1 minute before a demo; for permanent cloud photo storage, swap `FileStorageService` to Cloudinary's free tier.

---

## Architecture Overview (Layered MVC)

```text
Browser (HTML / CSS / JS / Inline SVG)
   ↓
Spring Security (Auth, BCrypt, CSRF, RBAC: CITIZEN / OFFICER / ADMIN)
   ↓
Controller Layer (MVC + Thymeleaf Views)
   ↓
Service Layer (Business Logic, Transactions, File Storage, CSV Export)
   ↓
Repository Layer (Spring Data JPA / JPQL with JOIN FETCH)
   ↓
MySQL (users, departments, complaints, complaint_history)
```

### Quick Viva Talking Points
1. **Why store photos on disk instead of MySQL BLOBs?** Keeps the database fast and backups small; only the UUID filename is stored in MySQL.
2. **Why UUID filenames + extension/MIME checks?** Prevents filename collisions, executable uploads, and path-traversal attacks.
3. **Why a separate `complaint_history` table?** Preserves a complete audit trail of every status change, remark, actor, and timestamp.
4. **How is department data isolation enforced?** Every Officer query filters by `department` (`findDetailByIdAndDepartment`); URL tampering returns `404`.
5. **Why soft deactivate departments instead of `DELETE`?** Preserves historical foreign-key links on old complaints.
6. **Why `JOIN FETCH` with `open-in-view=false`?** Prevents `LazyInitializationException` and avoids N+1 database queries.
7. **Why DTOs instead of binding `@Entity` directly to forms?** Prevents mass-assignment vulnerabilities (e.g., a Citizen cannot submit `role=ADMIN`).
