module com.example.dronegui {
    requires javafx.controls;
    requires javafx.fxml;

    requires org.controlsfx.controls;
    requires org.kordamp.bootstrapfx.core;

    opens com.example.dronegui to javafx.fxml;
    exports com.example.dronegui;
}