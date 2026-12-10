3. Update credentials in `src/main/resources/application.properties` if different from `root` / `root`:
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
