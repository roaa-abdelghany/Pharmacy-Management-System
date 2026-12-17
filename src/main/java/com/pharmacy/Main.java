package com.pharmacy;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage stage) throws Exception {

        try (var connection =
                     com.pharmacy.database.DatabaseConnection.getConnection()) {

            System.out.println("Database connected successfully!");
            System.out.println("Database URL: " + connection.getMetaData().getURL());

        }
        FXMLLoader loader = new FXMLLoader(
                Main.class.getResource("/fxml/login.fxml")
        );

        Scene scene = new Scene(loader.load(), 1000, 650);

        stage.setTitle("Pharmacy Management System");
        stage.setScene(scene);

        stage.setMinWidth(800);
        stage.setMinHeight(550);

        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
