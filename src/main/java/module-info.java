module org.example.fxapp {
    requires javafx.controls;
    requires javafx.fxml;

    opens org.example.fxapp to javafx.fxml, javafx.graphics;
    exports org.example.fxapp;
}