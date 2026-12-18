MEMBER 1 - AUTHENTICATION & USER MANAGEMENT

These files are written for the current repository structure:
- Java 21
- JavaFX 21.0.6
- SQLite JDBC
- Existing packages under com.pharmacy
- Existing database schema at /database/schema.sql

FILES INCLUDED
1. repository/UserRepository.java
2. service/AuthService.java
3. controller/LoginController.java
4. controller/UserController.java
5. resources/fxml/login.fxml (replace the existing file)
6. resources/fxml/users.fxml (new file)
7. login-sequence.puml

DO NOT REPLACE THESE EXISTING FILES
- model/User.java
- model/Role.java
- model/Permission.java
- util/PasswordUtil.java
- util/SessionManager.java
- database/DatabaseConnection.java
- database/DatabaseInitializer.java
- resources/database/schema.sql
- pom.xml

The existing User model already contains userId, name, username, email, passwordHash, roleId, and active.
The existing PasswordUtil uses PBKDF2WithHmacSHA256.
The existing schema stores users in users and links role permissions through role_permissions.

IMPORTANT INTEGRATION NOTES
1. The current Main.java is a temporary foundation screen. The team leader must approve and wire
   /fxml/login.fxml into Main.java before the login screen appears at startup.
2. LoginController opens /fxml/dashboard.fxml after successful login. Member 5 is responsible for
   the dashboard screen. If that FXML does not exist yet, the controller keeps the user logged in
   and displays a message instead of crashing.
3. The current schema seeds roles and permissions, but does not insert a first ADMIN user.
   The team must agree on a safe first-admin setup before testing login. Do not add a plain-text
   password directly to the database.
4. The users screen should be opened only by a user with MANAGE_USERS permission.
5. The existing SessionManager stores the current user in memory and is cleared by AuthService.logout().

MAIN.JAVA STARTUP CHANGE (TEAM LEADER APPROVAL REQUIRED)
After DatabaseInitializer.initializeDatabase(), the approved startup code can load the login FXML:

FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/login.fxml"));
Scene scene = new Scene(loader.load(), 900, 600);
stage.setTitle("Pharmacy Management System");
stage.setScene(scene);
stage.show();

Do not change Main.java independently because it is a shared file.

HOW TO ADD THE FILES
Copy each file into the matching path shown in the ZIP. In IntelliJ, use the existing package folders.
If a package folder does not exist, right-click src/main/java -> New -> Package and create it.
For FXML, use src/main/resources/fxml.

Build check:
mvn clean test
