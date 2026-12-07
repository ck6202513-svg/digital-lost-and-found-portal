# CampusFind 3D — Digital Lost & Found Portal

A full-stack, 3D animated **Digital Lost & Found Portal** for a college campus built with **Java 17, Spring Boot 3, Spring MVC, Spring Data JPA, Hibernate, Spring Security, Thymeleaf, Bootstrap 5, Three.js, GSAP, Chart.js, and MySQL**.

---

## Key Features

- **3D Glassmorphism UI/UX**: Interactive Three.js 3D campus object scene, GSAP scroll & entrance animations, CSS 3D perspective card tilts, dark navy / electric blue / cyan / purple palette, animated stat counters, drag-and-drop image previews, and responsive mobile support.
- **Full Authentication & Security**: Student registration, college email login, Remember Me, Forgot/Reset Password flow, BCrypt password hashing, role-based access (`ROLE_STUDENT`, `ROLE_ADMIN`), and CSRF protection.
- **Lost & Found Reporting**: Unique report codes (`LST-2026-XXXXX` / `FND-2026-XXXXX`), 11 campus categories, validated image uploads (max 5 MB), and duplicate submission protection.
- **Smart Lost & Found Matching Engine**: Automatically compares category, item title, description keywords, campus location, and date proximity to generate indicative percentage match scores and trigger instant match notifications.
- **Privacy-Safe Claim Workflow**: Students submit ownership explanations & identifying proof without leaking private contact info publicly. Admin verifies and transitions claims (`Pending` → `Under Review` → `Approved` / `Rejected` → `Returned`) with automatic item status updates.
- **Admin Command Center**: Manage students, moderate/delete item reports, review claims side-by-side, manage categories, broadcast campus alerts, and view Chart.js analytics.

---

## Project Structure

```
src/main/java/com/campus/lostfound/
├── config/          # WebMvcConfig, DataSeeder
├── controller/      # Home, Auth, StudentDashboard, Item, Claim, Notification, Profile, Admin
├── dto/             # Form & Match DTOs with Bean Validation
├── entity/          # User, AdminProfile, Category, Item, Claim, Notification, ActivityLog
├── exception/       # GlobalExceptionHandler & custom exceptions
├── repository/      # Spring Data JPA repositories & dynamic search queries
├── security/        # SecurityConfig, CustomUserDetailsService, CustomLoginSuccessHandler
└── service/         # Business logic & Smart MatchingService
src/main/resources/
├── sql/             # digital_lost_found.sql (MySQL schema & categories)
├── static/          # css/style.css, js/app.js, js/hero-3d.js, images/items/*.svg
├── templates/       # Thymeleaf views (landing, auth, student, items, claims, admin)
└── application.properties
```

---

## Prerequisites & Software Setup

1. **Java Development Kit (JDK) 17 or higher** (Temurin / Oracle / OpenJDK 17+).
2. **Apache Maven 3.8+** (or use an IDE with bundled Maven like IntelliJ IDEA / Eclipse / VS Code Extension Pack for Java).
3. **MySQL Server 8.0+** (or MySQL Community Server / XAMPP MySQL).
4. **IDE**: IntelliJ IDEA, Eclipse, or Visual Studio Code.

---

## MySQL Database Configuration

1. Start your **MySQL Server** on port `3306`.
2. Create the database (optional — `application.properties` also includes `createDatabaseIfNotExist=true`):
   ```sql
   CREATE DATABASE IF NOT EXISTS digital_lost_found
     CHARACTER SET utf8mb4
     COLLATE utf8mb4_unicode_ci;
   ```
   *(Optional)* You can also inspect or run the included schema script at `src/main/resources/sql/digital_lost_found.sql`.
3. Open `src/main/resources/application.properties` and update your MySQL credentials if different from `root` / `root`:
   ```properties
   spring.datasource.url=jdbc:mysql://localhost:3306/digital_lost_found?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
   spring.datasource.username=root
   spring.datasource.password=YOUR_MYSQL_PASSWORD
   ```

> **Quick Demo Mode (Without MySQL):** If you want to preview the app immediately without setting up MySQL first, run with the `dev` profile (`--spring.profiles.active=dev`), which uses an in-memory H2 database in MySQL compatibility mode.

---

## How to Run the Application

### Option 1: IntelliJ IDEA / Eclipse / VS Code
1. Open the `digital-lost-and-found-portal` folder as a **Maven Project**.
2. Wait for Maven dependencies to sync.
3. Run `DigitalLostFoundApplication.java` (`src/main/java/com/campus/lostfound/DigitalLostFoundApplication.java`).

### Option 2: Command Line (Maven)
```bash
mvn spring-boot:run
```
Or build and run the JAR:
```bash
mvn clean package
java -jar target/digital-lost-and-found-1.0.0.jar
```

4. Open your browser and visit:
   **`http://localhost:8080`**

---

## Default Test Credentials (Auto-Seeded on First Startup)

On startup, `DataSeeder` automatically creates the 11 campus categories, sample lost/found items, sample claims, notifications, and the following test accounts:

| Role | Email | Password |
| :--- | :--- | :--- |
| **Administrator** | `admin@campus.edu` | `Admin@123` |
| **Student 1** | `aarav.sharma@campus.edu` | `Student@123` |
| **Student 2** | `priya.patel@campus.edu` | `Student@123` |
| **Student 3** | `rohan.verma@campus.edu` | `Student@123` |
