module com.example.dronegui {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.desktop;
    requires org.opencv;

    requires org.controlsfx.controls;
    requires org.kordamp.bootstrapfx.core;

    opens com.example.dronegui;
    exports com.example.dronegui;
}