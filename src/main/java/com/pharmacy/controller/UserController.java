package com.pharmacy.controller;

import com.pharmacy.model.Role;
import com.pharmacy.model.User;
import com.pharmacy.service.AuthService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class UserController {

    @FXML
    private TextField nameField;
    @FXML
    private TextField usernameField;
    @FXML
    private TextField emailField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private ComboBox<String> roleComboBox;
    @FXML
    private TableView<User> usersTable;
    @FXML
    private TableColumn<User, Number> idColumn;
    @FXML
    private TableColumn<User, String> nameColumn;
    @FXML
    private TableColumn<User, String> usernameColumn;
    @FXML
    private TableColumn<User, String> emailColumn;
    @FXML
    private TableColumn<User, String> roleColumn;
    @FXML
    private TableColumn<User, String> statusColumn;
    @FXML
    private Label messageLabel;
    @FXML
    private Button activationButton;

    private final AuthService authService = new AuthService();
    private final ObservableList<User> users = FXCollections.observableArrayList();
    private final Map<Integer, String> roleNames = new HashMap<>();
    private User selectedUser;

    @FXML
    private void initialize() {
        idColumn.setCellValueFactory(data ->
                new javafx.beans.property.SimpleIntegerProperty(data.getValue().getUserId()));
        nameColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getName()));
        usernameColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getUsername()));
        emailColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getEmail()));
        roleColumn.setCellValueFactory(data ->
                new SimpleStringProperty(roleNames.getOrDefault(data.getValue().getRoleId(), "Unknown")));
        statusColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().isActive() ? "Active" : "Inactive"));

        usersTable.setItems(users);
        usersTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldUser, newUser) -> showSelectedUser(newUser)
        );

        loadRoles();
        refreshUsers();
    }

    private void loadRoles() {
        try {
            List<Role> roles = authService.getRoles();
            roleComboBox.getItems().clear();
            roleNames.clear();

            for (Role role : roles) {
                roleComboBox.getItems().add(role.getRoleName());
                roleNames.put(role.getRoleId(), role.getRoleName());
            }
        } catch (RuntimeException e) {
            showMessage(e.getMessage(), true);
        }
    }

    @FXML
    private void handleSave() {
        try {
            if (selectedUser == null) {
                authService.createUser(
                        nameField.getText(),
                        usernameField.getText(),
                        emailField.getText(),
                        passwordField.getText(),
                        getSelectedRoleId()
                );
                showMessage("User account created successfully.", false);
            } else {
                authService.updateUser(
                        selectedUser.getUserId(),
                        nameField.getText(),
                        usernameField.getText(),
                        emailField.getText(),
                        passwordField.getText(),
                        getSelectedRoleId()
                );
                showMessage("User account updated successfully.", false);
            }

            refreshUsers();
            clearForm();
        } catch (RuntimeException e) {
            showMessage(e.getMessage(), true);
        }
    }

    @FXML
    private void handleDeactivate() {
        if (selectedUser == null) {
            showMessage("Select a user first.", true);
            return;
        }

        boolean currentlyActive = selectedUser.isActive();
        String action = currentlyActive ? "Deactivate" : "Activate";
        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION,
                action + " " + selectedUser.getUsername() + "?",
                ButtonType.CANCEL,
                ButtonType.OK
        );
        confirmation.setHeaderText("Confirm account " + (currentlyActive ? "deactivation" : "activation"));

        Optional<ButtonType> result = confirmation.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }

        try {
            if (selectedUser.isActive()) {
                authService.deactivateUser(selectedUser.getUserId());
                showMessage("User account deactivated.", false);
            } else {
                authService.activateUser(selectedUser.getUserId());
                showMessage("User account activated.", false);
            }
            refreshUsers();
            clearForm();
        } catch (RuntimeException e) {
            showMessage(e.getMessage(), true);
        }
    }

    @FXML
    private void handleRefresh() {
        refreshUsers();
        showMessage("User list refreshed.", false);
    }

    @FXML
    private void handleClear() {
        clearForm();
        showMessage("", false);
    }

    private void refreshUsers() {
        try {
            users.setAll(authService.getUsers());
            usersTable.refresh();
        } catch (RuntimeException e) {
            showMessage(e.getMessage(), true);
        }
    }

    private void showSelectedUser(User user) {
        selectedUser = user;

        if (user == null) {
            return;
        }

        nameField.setText(user.getName());
        usernameField.setText(user.getUsername());
        emailField.setText(user.getEmail());
        passwordField.clear();
        roleComboBox.setValue(roleNames.get(user.getRoleId()));
        if (activationButton != null)
            activationButton.setText(user.isActive() ? "Deactivate Selected" : "Activate Selected");
        messageLabel.setText("Leave the password empty to keep the current password.");
    }

    private int getSelectedRoleId() {
        String selectedRole = roleComboBox.getValue();
        if (selectedRole == null || selectedRole.isBlank()) {
            throw new IllegalArgumentException("Select a role.");
        }
        return authService.getRoleId(selectedRole);
    }

    private void clearForm() {
        selectedUser = null;
        usersTable.getSelectionModel().clearSelection();
        nameField.clear();
        usernameField.clear();
        emailField.clear();
        passwordField.clear();
        roleComboBox.getSelectionModel().clearSelection();
    }

    private void showMessage(String message, boolean isError) {
        messageLabel.setText(message == null ? "" : message);
        messageLabel.setStyle(isError
                ? "-fx-text-fill: #B42318;"
                : "-fx-text-fill: #237A45;");
    }
}
