package com.pharmacy.controller;

import com.pharmacy.model.User;
import com.pharmacy.service.AuthService;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

public class LoginController {

    @FXML
    private TextField loginField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Label errorLabel;

    private final AuthService authService = new AuthService();

    @FXML
    private void handleLogin() {
        errorLabel.setText("");

        try {
            User user = authService.login(loginField.getText(), passwordField.getText());
            openDashboard(user);
        } catch (IllegalArgumentException | IllegalStateException | SecurityException e) {
            errorLabel.setText(e.getMessage());
        }
    }

    private void openDashboard(User user) {
        URL dashboardUrl = getClass().getResource("/fxml/dashboard.fxml");

        if (dashboardUrl == null) {
            errorLabel.setText("Login successful. The dashboard screen is not ready yet.");
            passwordField.clear();
            return;
        }

        try {
            Parent root = FXMLLoader.load(dashboardUrl);
            Stage stage = (Stage) loginField.getScene().getWindow();
            stage.setTitle("Pharmacy Management System - " + user.getUsername());
            stage.setScene(new Scene(root));
            stage.centerOnScreen();
        } catch (IOException e) {
            errorLabel.setText("You are logged in, but the dashboard could not be opened.");
        }
    }

    @FXML
    private void handleClear() {
        loginField.clear();
        passwordField.clear();
        errorLabel.setText("");
    }
}
