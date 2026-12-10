(all agent edits)
# CampusFind 3D — Digital Lost & Found Portal
A full-stack, 3D animated **Digital Lost & Found Portal** for a college campus built with **Java 17, Spring Boot 3, Spring MVC, Spring Data JPA, Hibernate, Spring Security, Thymeleaf, Bootstrap 5, Three.js, GSAP, Chart.js, and MySQL**.
---
## Table of Contents
1. [Key Features](#key-features)
2. [Technology Stack](#technology-stack)
3. [Model & System Architecture](#model--system-architecture)
   - [Layered MVC Architecture](#1-layered-mvc-architecture)
   - [Domain & Database Model Architecture (ERD)](#2-domain--database-model-architecture-erd)
   - [Smart Matching Engine Scoring Model](#3-smart-matching-engine-scoring-model)
   - [Claim & Item Status Lifecycle Model](#4-claim--item-status-lifecycle-model)
   - [Security & Privacy Model](#5-security--privacy-model)
4. [Project Structure](#project-structure)
5. [Prerequisites & Software Setup](#prerequisites--software-setup)
6. [MySQL Database Configuration](#mysql-database-configuration)
7. [How to Run the Application](#how-to-run-the-application)
8. [Default Test Credentials](#default-test-credentials)
9. [Testing](#testing)
---
## Key Features
- **3D Glassmorphism UI/UX**: Interactive Three.js WebGL hero scene (`hero-3d.js`), GSAP scroll & entrance animations, CSS 3D perspective card tilts, dark navy / electric blue / cyan / purple palette, animated stat counters, drag-and-drop image previews, and responsive mobile support.
- **Full Authentication & Security**: Student registration, college email login, 7-day Remember Me, Forgot/Reset Password token flow, BCrypt password hashing, role-based access (`ROLE_STUDENT`, `ROLE_ADMIN`), and CSRF protection.
- **Lost & Found Reporting**: Unique report codes (`LST-YYYY-XXXXX` / `FND-YYYY-XXXXX`), 11 campus categories, validated image uploads (JPG/JPEG/PNG/WEBP/GIF up to 5 MB), and duplicate submission protection.
- **Smart Lost & Found Matching Engine**: Automatically evaluates category, item title similarity, description/identifying keyword overlap, campus location proximity, and date proximity to generate indicative percentage match scores and trigger real-time `MATCH` notifications.
- **Privacy-Safe Claim Workflow**: Students submit ownership explanations and hidden identifying proof without exposing reporter contact details publicly. Administrators verify claims and transition statuses (`Pending` → `Under Review` → `Approved` / `Rejected` → `Returned`) with automatic item status cascades.
- **Admin Command Center**: Manage students, moderate/delete item reports, review claims side-by-side, manage categories, broadcast campus alerts, and monitor Chart.js analytics.
---
## Technology Stack
| Layer | Technologies |
| :--- | :--- |
| **Backend** | Java 17, Spring Boot 3.4.1 (`pom.xml`), Spring MVC, Spring Data JPA, Hibernate, Spring Security, Bean Validation |
| **Frontend** | HTML5, CSS3, JavaScript, Bootstrap 5.3, Bootstrap Icons, Thymeleaf (`thymeleaf-extras-springsecurity6`) |
| **3D & Visualization** | Three.js (r128), GSAP (3.12.5 + ScrollTrigger), CSS 3D Transforms & Glassmorphism, Chart.js (4.4.3) |
| **Database** | MySQL 8.0+ (default), H2 In-Memory in MySQL compatibility mode (`dev` & `test` profiles) |
| **Build & Tooling** | Maven (`pom.xml`), PowerShell launcher (`run-portal.ps1`), JUnit 5 & Spring Boot Test |
---
## Model & System Architecture
### 1. Layered MVC Architecture
The application follows a clean, decoupled **Spring Boot MVC + Service + Repository** architecture:3. Update credentials in `src/main/resources/application.properties` if different from `root` / `root`:
   ```properties
   spring.datasource.url=jdbc:mysql://localhost:3306/digital_lost_found?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
   spring.datasource.username=root
   spring.datasource.password=YOUR_MYSQL_PASSWORD
   ```
---
## How to Run the Application
### Option 1: PowerShell Launcher (No Global Maven Required)
Run in **Quick Demo Mode** (H2 in MySQL compatibility mode):
```powershell
powershell -ExecutionPolicy Bypass -File .\run-portal.ps1 -Mode dev -Port 8080
```
Or run connected to **MySQL**:
```powershell
powershell -ExecutionPolicy Bypass -File .\run-portal.ps1 -Mode mysql -Port 8080
```
### Option 2: IntelliJ IDEA / Eclipse / VS Code
1. Open the `digital-lost-and-found-portal` directory as a Maven project.
2. Run `DigitalLostFoundApplication.java` (pass `--spring.profiles.active=dev` if running without MySQL).
### Option 3: Maven CLI
```bash
mvn spring-boot:run
```
Or package and run the executable JAR:
```bash
mvn clean package
java -jar target/digital-lost-and-found-1.0.0.jar
```
Open in your browser: **`http://localhost:8080`**
---
## Default Test Credentials
On initial startup, `DataSeeder` seeds 11 categories, sample lost/found reports, sample claims, notifications, activity logs, and the following BCrypt-hashed accounts:
| Role | Email | Password | Dashboard |
| :--- | :--- | :--- | :--- |
| **Administrator** | `admin@campus.edu` | `Admin@123` | `/admin/dashboard` |
| **Student 1** | `aarav.sharma@campus.edu` | `Student@123` | `/dashboard` |
| **Student 2** | `priya.patel@campus.edu` | `Student@123` | `/dashboard` |
| **Student 3** | `rohan.verma@campus.edu` | `Student@123` | `/dashboard` |
---
## Testing
Run the JUnit 5 + Spring Boot `MockMvc` integration suite in `src/test/java/com/campus/lostfound/PortalIntegrationTests.java` (uses `src/test/resources/application.properties` with H2 in MySQL mode):
```bash
mvn test
```
