package com.pharmacy.service;

import com.pharmacy.model.Role;
import com.pharmacy.model.User;
import com.pharmacy.repository.UserRepository;
import com.pharmacy.util.PasswordUtil;
import com.pharmacy.util.SessionManager;
import com.pharmacy.util.ValidationUtil;

import java.util.List;
import java.util.Optional;

public class AuthService {

    private final UserRepository userRepository;

    public AuthService() {
        this(new UserRepository());
    }

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User login(String usernameOrEmail, String password) {
        if (!ValidationUtil.isNotBlank(usernameOrEmail) || !ValidationUtil.isNotBlank(password)) {
            throw new IllegalArgumentException("Enter your username or email and password.");
        }

        User user = userRepository.findByLogin(usernameOrEmail.trim())
                .orElseThrow(() -> new IllegalArgumentException("Incorrect username/email or password."));

        if (!user.isActive() || !PasswordUtil.verifyPassword(password, user.getPasswordHash())) {
            throw new IllegalArgumentException("Incorrect username/email or password.");
        }

        SessionManager.login(user);
        return user;
    }


    public boolean hasUsers() {
        return userRepository.countUsers() > 0;
    }

    public User createInitialAdmin(String name, String username, String email, String password) {
        if (userRepository.countUsers() > 0) {
            throw new IllegalStateException("An administrator or user account already exists. Ask an administrator to create accounts.");
        }
        validateUserDetails(name, username, email, 1);
        if (!ValidationUtil.isNotBlank(password) || password.length() < 8) {
            throw new IllegalArgumentException("Choose a password with at least 8 characters.");
        }
        User admin = new User(0, name.trim(), username.trim(), email.trim(),
                PasswordUtil.hashPassword(password), 1, true);
        userRepository.insert(admin);
        return admin;
    }

    public void logout() {
        SessionManager.logout();
    }

    public List<User> getUsers() {
        requirePermission("MANAGE_USERS");
        return userRepository.findAll();
    }

    public List<Role> getRoles() {
        requirePermission("MANAGE_USERS");
        return userRepository.findAllRoles();
    }

    public String getRoleName(int roleId) {
        return userRepository.findRoleName(roleId).orElse("Unknown");
    }

    public int getRoleId(String roleName) {
        return userRepository.findAllRoles().stream()
                .filter(role -> role.getRoleName().equalsIgnoreCase(roleName))
                .map(Role::getRoleId)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Select a valid role."));
    }

    public User createUser(String name, String username, String email, String password, int roleId) {
        requirePermission("MANAGE_USERS");
        validateUserDetails(name, username, email, roleId);

        if (!ValidationUtil.isNotBlank(password)) {
            throw new IllegalArgumentException("Password is required for a new user.");
        }

        if (userRepository.usernameExists(username.trim(), 0)) {
            throw new IllegalArgumentException("This username is already in use.");
        }

        if (userRepository.emailExists(email.trim(), 0)) {
            throw new IllegalArgumentException("This email is already in use.");
        }

        User user = new User(
                0,
                name.trim(),
                username.trim(),
                email.trim(),
                PasswordUtil.hashPassword(password),
                roleId,
                true
        );

        userRepository.insert(user);
        return user;
    }

    public void updateUser(int userId, String name, String username, String email,
                           String newPassword, int roleId) {
        requirePermission("MANAGE_USERS");
        validateUserDetails(name, username, email, roleId);

        if (userRepository.usernameExists(username.trim(), userId)) {
            throw new IllegalArgumentException("This username is already in use.");
        }

        if (userRepository.emailExists(email.trim(), userId)) {
            throw new IllegalArgumentException("This email is already in use.");
        }

        String passwordHash = null;
        if (ValidationUtil.isNotBlank(newPassword)) {
            passwordHash = PasswordUtil.hashPassword(newPassword);
        }

        boolean active = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("The selected user was not found."))
                .isActive();
        User user = new User(
                userId, name.trim(), username.trim(), email.trim(), passwordHash, roleId, active
        );
        userRepository.update(user);
    }

    public void assignRole(int userId, int roleId) {
        requirePermission("MANAGE_USERS");

        if (!userRepository.roleExists(roleId)) {
            throw new IllegalArgumentException("Select a valid role.");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("The selected user was not found."));

        user.setRoleId(roleId);
        userRepository.update(user);
    }

    public void deactivateUser(int userId) {
        requirePermission("MANAGE_USERS");

        Optional<User> currentUser = SessionManager.getCurrentUser();
        if (currentUser.isPresent() && currentUser.get().getUserId() == userId) {
            throw new IllegalArgumentException("You cannot deactivate the account you are currently using.");
        }

        userRepository.deactivate(userId);
    }

    public void activateUser(int userId) {
        requirePermission("MANAGE_USERS");
        userRepository.activate(userId);
    }

    public boolean hasPermission(String permissionName) {
        Optional<User> currentUser = SessionManager.getCurrentUser();
        return currentUser.isPresent()
                && userRepository.hasPermission(currentUser.get().getRoleId(), permissionName);
    }

    private void validateUserDetails(String name, String username, String email, int roleId) {
        ValidationUtil.requireNotBlank(name, "Name");
        ValidationUtil.requireNotBlank(username, "Username");
        ValidationUtil.requireNotBlank(email, "Email");

        if (!ValidationUtil.isValidEmail(email.trim())) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }

        if (!userRepository.roleExists(roleId)) {
            throw new IllegalArgumentException("Select a valid role.");
        }
    }

    private void requirePermission(String permissionName) {
        User currentUser = SessionManager.getCurrentUser()
                .orElseThrow(() -> new IllegalStateException("Please log in first."));

        if (!userRepository.hasPermission(currentUser.getRoleId(), permissionName)) {
            throw new SecurityException("You do not have permission to perform this action.");
        }
    }
}
