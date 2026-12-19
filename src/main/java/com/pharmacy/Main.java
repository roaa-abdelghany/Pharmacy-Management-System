
package com.pharmacy;

import com.pharmacy.database.DatabaseInitializer;
import com.pharmacy.service.DatabaseBackupService;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

import java.io.IOException;

public class Main extends Application {

    @Override
    public void start(Stage stage) {
        try {
            try {
                new DatabaseBackupService().createStartupBackupIfNeeded();
            } catch (Exception backupError) {
                // A backup warning must not prevent staff from opening the application.
                System.err.println("Automatic database backup could not be created: " + backupError.getMessage());
            }
            DatabaseInitializer.initializeDatabase();

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/login.fxml")
            );

            Parent root = loader.load();

            Scene scene = new Scene(root);

            stage.setTitle("Pharmacy Management System - Login");
            stage.setScene(scene);
            stage.setResizable(false);
            stage.show();

        } catch (IOException e) {
            e.printStackTrace();

            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Startup Error");
            alert.setHeaderText("Could not load Login screen");
            alert.setContentText(e.getMessage());
            alert.showAndWait();

        } catch (Exception e) {
            e.printStackTrace();

            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Database Error");
            alert.setHeaderText("Could not initialize the application");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
