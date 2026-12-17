package com.pharmacy;

import com.pharmacy.database.DatabaseInitializer;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/** Temporary foundation verification screen; replace with the Login screen during UI implementation. */
public class Main extends Application {
    @Override
    public void start(Stage stage) {
        try {
            DatabaseInitializer.initializeDatabase();
            Label title = new Label("Pharmacy Management System");
            title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");
            Label status = new Label("Shared foundation is running. SQLite database initialized successfully.");
            Label note = new Label("This is a temporary startup screen. The team will implement the real Login UI.");
            VBox root = new VBox(12, title, status, note);
            root.setPadding(new Insets(24));
            stage.setTitle("Pharmacy Management System - Foundation Check");
            stage.setScene(new Scene(root, 560, 190));
            stage.show();
        } catch (Exception e) {
            Label error = new Label("Startup failed: " + e.getMessage());
            error.setWrapText(true);
            VBox root = new VBox(error);
            root.setPadding(new Insets(24));
            stage.setTitle("Pharmacy Management System - Startup Error");
            stage.setScene(new Scene(root, 560, 190));
            stage.show();
            e.printStackTrace();
        }
    }
    public static void main(String[] args) { launch(args); }
}
