package com.pharmacy.util;

import com.pharmacy.model.User;
import java.util.Optional;

/** In-memory session for this single-desktop-app project. */
public final class SessionManager {
    private static User currentUser;
    private SessionManager() { }
    public static synchronized void login(User user) {
        if (user == null || !user.isActive()) throw new IllegalArgumentException("An active user is required.");
        currentUser = user;
    }
    public static synchronized void logout() { currentUser = null; }
    public static synchronized Optional<User> getCurrentUser() { return Optional.ofNullable(currentUser); }
    public static synchronized boolean isLoggedIn() { return currentUser != null; }
}
