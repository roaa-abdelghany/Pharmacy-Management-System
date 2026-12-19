package com.pharmacy.controller;

import com.pharmacy.model.User;
import com.pharmacy.service.AuthService;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.layout.GridPane;
import javafx.geometry.Insets;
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

    @FXML
    private Button createAdminButton;

    private final AuthService authService = new AuthService();

    @FXML
    private void initialize() {
        try {
            boolean firstRun = !authService.hasUsers();
            createAdminButton.setVisible(firstRun);
            createAdminButton.setManaged(firstRun);
        } catch (RuntimeException ex) {
            errorLabel.setText("Could not check the user database: " + ex.getMessage());
        }
    }

    @FXML
    private void handleCreateFirstAdmin() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("First-time setup");
        dialog.setHeaderText("Create the first administrator account");
        ButtonType create = new ButtonType("Create Administrator", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(create, ButtonType.CANCEL);
        TextField name = new TextField();
        name.setPromptText("Full name");
        TextField username = new TextField();
        username.setPromptText("Username");
        TextField email = new TextField();
        email.setPromptText("Email address");
        PasswordField password = new PasswordField();
        password.setPromptText("At least 8 characters");
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(12));
        grid.addRow(0, new Label("Full name"), name);
        grid.addRow(1, new Label("Username"), username);
        grid.addRow(2, new Label("Email"), email);
        grid.addRow(3, new Label("Password"), password);
        dialog.getDialogPane().setContent(grid);
        dialog.showAndWait().filter(create::equals).ifPresent(button -> {
            try {
                authService.createInitialAdmin(name.getText(), username.getText(), email.getText(), password.getText());
                errorLabel.setStyle("-fx-text-fill: #15803d;");
                errorLabel.setText("Administrator created. Sign in with your new username and password.");
                createAdminButton.setVisible(false);
                createAdminButton.setManaged(false);
            } catch (RuntimeException ex) {
                errorLabel.setStyle("-fx-text-fill: #B42318;");
                errorLabel.setText(ex.getMessage());
            } finally {
                password.clear();
            }
        });
    }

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
        URL dashboardUrl = getClass().getResource("/fxml/app-shell.fxml");

        if (dashboardUrl == null) {
            errorLabel.setText("Login successful. The dashboard screen is not ready yet.");
            passwordField.clear();
            return;
        }

        try {
            Parent root = FXMLLoader.load(dashboardUrl);
            Stage stage = (Stage) loginField.getScene().getWindow();
            stage.setTitle("Pharmacy Management System - " + user.getUsername());
            stage.setResizable(true);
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
