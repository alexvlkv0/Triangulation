package org.example.fxapp;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class TriangulationApplication extends Application {

    @Override
    public void start(Stage stage) {
        FXMLloader fxmlloader = new FXMLloader(TriangulationApplication.class.getResource("main.fxml"));
        Scene scene = new Scene(fxmlloader.load(), 800, 600);
        stage.setTitle("Triangulation util");
        stage.show();
    }
}
