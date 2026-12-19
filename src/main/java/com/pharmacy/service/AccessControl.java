package com.pharmacy.service;

import com.pharmacy.model.User;
import com.pharmacy.repository.UserRepository;
import com.pharmacy.util.SessionManager;

public final class AccessControl {
    private static final UserRepository USERS = new UserRepository();

    private AccessControl() {
    }

    public static User requireAuthenticated() {
        return SessionManager.getCurrentUser()
                .orElseThrow(() -> new SecurityException("Please log in before using this function."));
    }

    public static void require(String permission) {
        User user = requireAuthenticated();
        if (!USERS.hasPermission(user.getRoleId(), permission)) {
            throw new SecurityException("Your account does not have permission: " + permission);
        }
    }

    public static boolean has(String permission) {
        return SessionManager.getCurrentUser()
                .map(user -> USERS.hasPermission(user.getRoleId(), permission))
                .orElse(false);
    }
}
