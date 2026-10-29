package com.example.dronegui;

import javafx.application.Application;
import javafx.geometry.Orientation;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.stage.Stage;

import java.io.IO;

public class Launcher extends Application {

    TextArea userGuideText = new TextArea();
    TextArea droneInfoText = new TextArea();
    TextArea buttonInfoText = new TextArea();
    TextArea virtualMapText = new TextArea();
    TextArea videoPlaceholderText = new TextArea();
    TextArea videoStreamText = new TextArea();
    TextArea streamPlaceholderText = new TextArea();

    Button takeOffButton = new Button("TakeOff/Land");
    Button streamButton = new Button("Steam on/off");
    Button stopButton = new Button("Emergency STOP");


    @Override
    public void start(Stage stage) {

        //Initializes the TelloDrone class
        TelloDrone drone = new TelloDrone();

        drone.setLogToConsole(true);

        //Tries to connect to Tello Drone
//        if (!drone.connect()) {
//            System.out.println("Could not connect to Tello.");
//            return;
//        }

//        System.out.println("Battery: " + drone.getBatteryPercentage());
//        drone.streamOn();

        //Area for all text areas in the code
        userGuideText.setPrefSize(265, 375);
        userGuideText.setFont(Font.font("Georgia",18));
        userGuideText.setText("USERGUIDE:\n" +
                "W - Go Forward\n" +
                "S - Go Backwards\n" +
                "A - Go Left\n" +
                "D - Go Right\n" +
                "Q - Turn Clockwise\n" +
                "E - Turn CounterClockwise\n" +
                "X - Emergency STOP");
        userGuideText.setEditable(false);
        //For potential editing of the text in the textBoxes. Not a necessity, but could be useful to make it look pretty
//        TextFlow textFlow = new TextFlow();
//        textFlow.setLayoutX(0);

        droneInfoText.setPrefSize(240, 175);
        droneInfoText.setFont(Font.font("Georgia", 18));
        droneInfoText.setText("DRONE INFO\n" +
                "BATTERY: 85%\n" +
                "CURRENT SESSIONS:\n20 min");
        droneInfoText.setEditable(false);

        buttonInfoText.setPrefSize(495, 375);
        buttonInfoText.setFont(Font.font("Georgia", 18));
        buttonInfoText.setText("BUTTON INFORMATION\n" +
                "Takeoff/Land: Makes the drone hover about 1 meter off\nthe ground. If The drone is already airborne, then\nattempts to land\n\n" +
                "Stream on/off: Turns the videostream of the drones\nbuilt-in camera on, and displays it below.\nIf already on, turn off videostream\n\n" +
                "Emergency STOP: When pressed, the drone will shutdown\nand fall to the ground.\nOnly use under risk of damage or harm to others, as it\ncould damage the drone");
        buttonInfoText.setEditable(false);

        virtualMapText.setPrefSize(500, 100);
        virtualMapText.setFont(Font.font("Georgia", 18));
        virtualMapText.setText("Virtual Map");
        virtualMapText.setEditable(false);

        videoPlaceholderText.setPrefSize(500, 900);
        videoPlaceholderText.setFont(Font.font("Georgia", 18));
        videoPlaceholderText.setText("PLACE FOR THE MAP\nTHIS IS PLACEHOLDER CALM DOWN");
        videoPlaceholderText.setEditable(false);

        videoStreamText.setPrefSize(500, 100);
        videoStreamText.setFont(Font.font("Georgia", 18));
        videoStreamText.setText("Drone Videostream");
        videoStreamText.setEditable(false);

        streamPlaceholderText.setPrefSize(500, 900);
        streamPlaceholderText.setFont(Font.font("Georgia", 18));
        streamPlaceholderText.setText("PLACE FOR THE VIDEOSTREAM\nTHIS IS PLACEHOLDER CALM DOWN");
        streamPlaceholderText.setEditable(false);


        //Place for all the buttons in the code
        takeOffButton.setPrefSize(240, 65);
        takeOffButton.setFont(Font.font("Georgia", 18));
        takeOffButton.setOnAction(e -> {
            drone.takeoff();
            IO.println("TakeOff/Land was pressed");
        });
        streamButton.setPrefSize(240, 65);
        streamButton.setFont(Font.font("Georgia", 18));
        streamButton.setOnAction(e -> {
            IO.println("Stream on/off was pressed");
        });
        stopButton.setPrefSize(240, 65);
        stopButton.setFont(Font.font("Georgia", 18));
        stopButton.setOnAction(e -> {
            IO.println("Emergency STOP was pressed");
        });
                        //The upper part of the GUI
        SplitPane root = new SplitPane(new  HBox(new VBox(userGuideText),
                new HBox(new VBox(droneInfoText, takeOffButton, streamButton, stopButton)),
                new VBox(buttonInfoText)),

                //The lower part of the GUI
                new HBox(new VBox(virtualMapText, videoPlaceholderText), new HBox(new VBox(videoStreamText, streamPlaceholderText))));

        //Sets the orientation of the SplitPane class to be vertical instead of the default horizontal
        root.setOrientation(Orientation.VERTICAL);

        Scene scene = new Scene(root, 1000, 750);

        //Method for the scene to take keyboard inputs, still needs testing
        scene.setOnKeyPressed(event -> {
            String keyText = event.getText();
            if (keyText.equals("w")) {
                IO.println("You just pressed W");
                drone.goForward(50);
            }
            if (keyText.equals("a")) {
                IO.println("You just pressed A");
                drone.goLeft(50);
            }
            if (keyText.equals("d")) {
                IO.println("You just pressed D");
                drone.goRight(50);
            }
            if (keyText.equals("s")) {
                IO.println("You just pressed S");
                drone.goBackwards(50);
            }
            if (keyText.equals("q")) {
                IO.println("You just pressed Q");
                drone.rotateCounterClockwise(90);
            }
            if (keyText.equals("e")) {
                IO.println("You just pressed e");
                drone.rotateClockwise(90);
            }
            if (keyText.equals("x")) {
                IO.println("You just pressed X");
                drone.emergency();
            }
        });

        stage.setTitle("Manual Drone Control");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {



        launch();
    }
}
