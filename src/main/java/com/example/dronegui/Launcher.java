package com.example.dronegui;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.stage.Stage;

import java.io.IO;

import javafx.application.Platform;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import org.opencv.core.Core;
import org.opencv.core.Mat;
import org.opencv.core.MatOfByte;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.videoio.VideoCapture;
import org.opencv.videoio.Videoio;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.time.Duration;
import java.time.Instant;

public class Launcher extends Application {

    TextArea userGuideText = new TextArea();
    TextArea droneInfoText = new TextArea();
    TextArea buttonInfoText = new TextArea();
    TextArea virtualMapText = new TextArea();
    TextArea videoStreamText = new TextArea();

    Button takeOffButton = new Button("TakeOff/Land");
    Button stopButton = new Button("Emergency STOP");
    Button batteryButton = new Button("Refresh Battery");
    Button streamButton = new Button("Stream on/off");
    Button cameraCalibrationButton = new Button("Camera Calibration");
    Button markerGeneratorButton = new Button("markerGenerator");
    Button PathToID0 = new Button("PathToID0");
    Button PathToID1 = new Button("PathToID1");
    Button PathToID2 = new Button("PathToID2");

    ImageView streamView = new ImageView();
    ImageView mapView = new ImageView();

    // Volatile is used so that the video loop always sees the latest value of this boolean
    volatile boolean streaming = false;

    //Keeps track of whether the drone is in the air so that the TakeOff/Land button knows the state
    volatile boolean flying = false;
    markerPoseEstimation pose = new markerPoseEstimation();

    final Instant startTime = Instant.now();
    String batteryText = "Not connected";

    @Override
    public void start(Stage stage) {

        System.loadLibrary(Core.NATIVE_LIBRARY_NAME);

        //Initializes the TelloDrone class
        TelloDrone drone = new TelloDrone();

        drone.setLogToConsole(true);

        //Boolean to open the GUI either way
        boolean connected = drone.connect();

        if (connected) {
            System.out.println("Battery: " + drone.getBatteryPercentage());
            drone.streamOn();
        } else {
            System.out.println("Could not connect to Tello. Opening GUI without drone.");
        }

        //Area for all text areas in the code
        userGuideText.setPrefSize(265, 375);
        userGuideText.setFont(Font.font("Georgia", 18));
        userGuideText.setText("USERGUIDE:\n" +
                "W - Go Forward\n" +
                "S - Go Backwards\n" +
                "A - Go Left\n" +
                "D - Go Right\n" +
                "Q - Turn Clockwise\n" +
                "E - Turn CounterClockwise\n" +
                "X - Emergency STOP");
        userGuideText.setEditable(false);

        //Area for battery percentage
        droneInfoText.setPrefSize(240, 175);
        droneInfoText.setFont(Font.font("Georgia", 18));
        String battery;
        if (connected) {
            battery = drone.getBatteryPercentage() + "%";
        } else {
            battery = "Not connected";
        }

        batteryText = battery;
        updateDroneInfo();
        droneInfoText.setEditable(false);

        Timeline sessionTimer = new Timeline(new KeyFrame(javafx.util.Duration.seconds(1), e -> updateDroneInfo()));
        sessionTimer.setCycleCount(Timeline.INDEFINITE);
        sessionTimer.play();

        //Area for information to the user
        buttonInfoText.setPrefSize(495, 375);
        buttonInfoText.setFont(Font.font("Georgia", 13));
        buttonInfoText.setWrapText(true);
        buttonInfoText.setText("BUTTON INFORMATION\n" +
                "Takeoff/Land: Makes the drone hover about 1 meter off the ground. If the drone is already airborne, then attempts to land\n\n" +
                "Refresh Battery: Updates the battery of the from the previous taken battery percentage when launching the program\n\n" +
                "Emergency STOP: When pressed, the drone will shutdown and fall to the ground. Only use under risk of damage or harm to others, as it could damage the drone\n\n" +
                "Stream on/off: Turns the video stream of the drones built-in camera on, and displays it below. If already on, turn off videostream\n\n" +
                "Camera Calibration: Connects and opens a window to perform camera calibration needed for the drone\n\n" +
                "markerGenerator: Creates a folder of markers\n\n" +
                "Path to ID 0, 1 and 2: Clicking one of of the three button determines which id the drone should fly towards\n\n");

        buttonInfoText.setEditable(false);

        //Header labels for the map and video areas
        virtualMapText.setPrefSize(500, 100);
        virtualMapText.setFont(Font.font("Georgia", 18));
        virtualMapText.setText("Virtual Map");
        virtualMapText.setEditable(false);

        videoStreamText.setPrefSize(500, 100);
        videoStreamText.setFont(Font.font("Georgia", 18));
        videoStreamText.setText("Drone Videostream");
        videoStreamText.setEditable(false);

        //Place for all the buttons in the code
        takeOffButton.setPrefSize(240, 65);
        takeOffButton.setFont(Font.font("Georgia", 18));
        takeOffButton.setOnAction(e -> {
            IO.println("TakeOff/Land was pressed");
            drone.takeoff();
            drone.goUp(20);
//            if (!flying) {
//                if (drone.takeoff()) flying = true;
//            } else {
//                if (drone.land()) flying = false;
//            }
        });

        streamButton.setPrefSize(160, 45);
        streamButton.setFont(Font.font("Georgia", 16));
        streamButton.setOnAction(e -> {
            if (streaming) {
                streaming = false;
                return;
            }
            streaming = true;

            //Runs on its own thread so that it can draw frames on the gui independently
            Thread thread = new Thread(() -> {
                drone.streamOn();
                VideoCapture capture = new VideoCapture("udp://0.0.0.0:11111", Videoio.CAP_FFMPEG);
                Mat frame = new Mat();
                MatOfByte buffer = new MatOfByte();

                boolean poseReady = pose.prepare();

                //Keeps going when stream is on and a frame was read correctly
                while (streaming && capture.read(frame)) {
                    if (poseReady) pose.processFrame(frame);

                    Imgcodecs.imencode(".bmp", frame, buffer);
                    Image image = new Image(new ByteArrayInputStream(buffer.toArray()));
                    Platform.runLater(() -> streamView.setImage(image));
                }
                capture.release();
                drone.streamOff();
                streaming = false;
            });
            thread.setDaemon(true);
            thread.start();
        });

        cameraCalibrationButton.setPrefSize(160, 45);
        cameraCalibrationButton.setFont(Font.font("Georgia", 16));
        cameraCalibrationButton.setOnAction(e -> {
            if (streaming) {
                System.out.println("Turn the stream off before starting calibration");
                return;
            }
            //Runs calibration on its own thread so the GUI does not freeze
            Thread thread = new Thread(() -> {
                CameraCalibration cameraCalibration = new CameraCalibration();
                cameraCalibration.CamCalibration(drone);
            });
            thread.setDaemon(true);
            thread.start();
        });

        markerGeneratorButton.setPrefSize(160, 45);
        markerGeneratorButton.setFont(Font.font("Georgia", 16));
        markerGeneratorButton.setOnAction(e -> {
            //Generates the ArUco marker images on their own thread so the GUI does not freeze
            Thread thread = new Thread(() -> {
                markerGenerator generator = new markerGenerator();
                generator.generateMarker(400, 1);
                System.out.println("Markers saved to the ArucoMarkersFolder");
            });
            thread.setDaemon(true);
            thread.start();
        });

        PathToID0.setPrefSize(160, 45);
        PathToID0.setFont(Font.font("Georgia", 16));
        PathToID0.setOnAction(e -> {
            //Flies the path on its own thread so the GUI does not freeze. Also reads the marker currently seen and the distance
            Thread thread = new Thread(() -> {
                int seenID = pose.getSeenId();
                double distance = pose.getSeenDistanceCm();

                //Path 1-0: only runs if marker 1 is seen within the allowed distance for pose estimation. Then shows the path on the map and flies it
                if (PathChecker.canStartPath(seenID, 1, distance)) {
                    System.out.println("Marker 1 is within range");
                    showMap("1-0");
                    try {
                        System.out.println("Took path to ID 0");
                        Thread.sleep(3000);
                        System.out.println("Turned 180 degrees clockwise");
                        drone.rotateClockwise(180);
                        Thread.sleep(3000);
                        System.out.println("Moved forward 200cm");
                        drone.goForward(250);
                        Thread.sleep(3000);
                        System.out.println("Land");
                        drone.land();
                    } catch (InterruptedException w) {
                        Thread.currentThread().interrupt();
                    }
                }

                //Path 2-0: only runs if marker 2 is seen within the allowed distance for pose estimation. Then shows the path on the map and flies it
                if (PathChecker.canStartPath(seenID, 2, distance)) {
                    System.out.println("Marker 2 is within range");
                    showMap("2-0");
                    try {
                        System.out.println("Took path to ID 0");
                        Thread.sleep(3000);
                        System.out.println("Turned 180 degrees clockwise");
                        drone.rotateClockwise(180);
                        Thread.sleep(4000);
                        System.out.println("Moved forward 230cm");
                        drone.goForward(230);
                        Thread.sleep(4000);
                        System.out.println("Moved Clockwise 90 degrees");
                        drone.rotateCounterClockwise(90);
                        Thread.sleep(4000);
                        System.out.println("Moved forward 160cm");
                        drone.goForward(120);
                        Thread.sleep(4000);
                        System.out.println("Land");
                        drone.land();

                    } catch (InterruptedException w) {
                        Thread.currentThread().interrupt();
                    }
                }
            });
            thread.setDaemon(true);
            thread.start();
        });


        PathToID1.setPrefSize(160, 45);
        PathToID1.setFont(Font.font("Georgia", 16));
        PathToID1.setOnAction(e -> {
            Thread thread = new Thread(() -> {
                int seenID = pose.getSeenId();
                double distance = pose.getSeenDistanceCm();

                //Path 0-1: only runs if marker 0 is seen within the allowed distance for pose estimation. Then shows the path on the map and flies it
                if (PathChecker.canStartPath(seenID, 0, distance)) {
                    System.out.println("Marker 0 is within range");
                    showMap("0-1");
                    try {
                        System.out.println("Took path to ID 0");
                        Thread.sleep(3000);
                        System.out.println("Turned 180 degrees clockwise");
                        drone.rotateClockwise(180);
                        Thread.sleep(3000);
                        System.out.println("Moved forward 200cm");
                        drone.goForward(250);
                        Thread.sleep(3000);
                        System.out.println("Land");
                        drone.land();
                    } catch (InterruptedException w) {
                        Thread.currentThread().interrupt();
                    }
                }

                //Path 2-1: only runs if marker 2 is seen within the allowed distance for pose estimation. Then shows the path on the map and flies it
                if (PathChecker.canStartPath(seenID, 2, distance)) {
                    System.out.println("Marker 2 is within range");
                    showMap("2-1");
                    try {
                        System.out.println("Took path to ID 1");
                        Thread.sleep(3000);
                        System.out.println("Turned 180 degrees clockwise");
                        drone.rotateClockwise(180);
                        Thread.sleep(4000);
                        System.out.println("Moved forward 160cm");
                        drone.goForward(160);
                        Thread.sleep(4000);
                        System.out.println("Moved Clockwise 90 degrees");
                        drone.rotateClockwise(90);
                        Thread.sleep(4000);
                        System.out.println("Moved forward 120cm");
                        drone.goForward(120);
                        Thread.sleep(4000);
                        System.out.println("Land");
                        drone.land();
                    } catch (InterruptedException w) {
                        Thread.currentThread().interrupt();
                    }
                }
            });
            thread.setDaemon(true);
            thread.start();
        });

        PathToID2.setPrefSize(160, 45);
        PathToID2.setFont(Font.font("Georgia", 16));
        PathToID2.setOnAction(e -> {
            Thread thread = new Thread(() -> {
                int seenID = pose.getSeenId();
                double distance = pose.getSeenDistanceCm();

                //Path 0-2: only runs if marker 0 is seen within the allowed distance for pose estimation. Then shows the path on the map and flies it
                if (PathChecker.canStartPath(seenID, 0, distance)) {
                    System.out.println("Marker 0 is within range");
                    showMap("0-2");
                    try {
                        System.out.println("Took path to ID 2");
                        Thread.sleep(3000);
                        System.out.println("Turned 180 degrees clockwise");
                        drone.rotateClockwise(180);
                        Thread.sleep(4000);
                        System.out.println("Moved forward 160cm");
                        drone.goForward(160);
                        Thread.sleep(4000);
                        System.out.println("Moved Clockwise 90 degrees");
                        drone.rotateClockwise(90);
                        Thread.sleep(4000);
                        System.out.println("Moved forward 230cm");
                        drone.goForward(230);
                        Thread.sleep(4000);
                        System.out.println("Land");
                        drone.land();
                    } catch (InterruptedException w) {
                        Thread.currentThread().interrupt();
                    }
                }

                //Path 1-2: only runs if marker 1 is seen within the allowed distance for pose estimation. Then shows the path on the map and flies it
                if (PathChecker.canStartPath(seenID, 1, distance)) {
                    System.out.println("Marker 1 is within range");
                    showMap("1-2");
                    try {
                        System.out.println("Took path to ID 2");
                        Thread.sleep(3000);
                        System.out.println("Turned 180 degrees clockwise");
                        drone.rotateClockwise(180);
                        Thread.sleep(4000);
                        System.out.println("Moved forward 120cm");
                        drone.goForward(120);
                        Thread.sleep(4000);
                        System.out.println("Moved counterClockwise 90 degrees");
                        drone.rotateCounterClockwise(90);
                        Thread.sleep(4000);
                        System.out.println("Moved forward 160cm");
                        drone.goForward(160);
                        Thread.sleep(4000);
                        System.out.println("Land");
                        drone.land();

                    } catch (InterruptedException w) {
                        Thread.currentThread().interrupt();
                    }
                }
            });
            thread.setDaemon(true);
            thread.start();
        });
        stopButton.setPrefSize(240, 65);
        stopButton.setFont(Font.font("Georgia", 18));
        stopButton.setOnAction(e -> {
            IO.println("Emergency STOP was pressed");
            drone.emergency();
            flying = false;
        });

        batteryButton.setPrefSize(240, 65);
        batteryButton.setFont(Font.font("Georgia", 18));
        batteryButton.setOnAction(e -> {
            Thread thread = new Thread(() -> {
                int level = drone.getBatteryPercentage();
                Platform.runLater(() -> {
                    batteryText = level + "%";
                    updateDroneInfo();
                });
            });
            thread.setDaemon(true);
            thread.start();
        });

        streamView.setPreserveRatio(true);
        streamView.setFitWidth(500);

        mapView.setPreserveRatio(true);
        mapView.setFitWidth(500);
        mapView.setFitHeight(250);
        loadMap();

        //The upper part of the GUI and styling for the GUI
        HBox pathButtons = new HBox(5, PathToID0, PathToID1, PathToID2);
        pathButtons.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        StackPane mapHeader = new StackPane(virtualMapText, pathButtons);
        mapHeader.setMinHeight(Region.USE_PREF_SIZE);
        StackPane.setAlignment(pathButtons, Pos.BOTTOM_CENTER);
        StackPane.setMargin(pathButtons, new Insets(0, 0, 8, 0));

        HBox videoButtons = new HBox(5, streamButton, cameraCalibrationButton, markerGeneratorButton);
        videoButtons.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        StackPane videoHeader = new StackPane(videoStreamText, videoButtons);
        videoHeader.setMinHeight(Region.USE_PREF_SIZE);
        StackPane.setAlignment(videoButtons, Pos.BOTTOM_CENTER);
        StackPane.setMargin(videoButtons, new Insets(0, 0, 8, 0));

        VBox mapPictures = new VBox(mapView);
        mapPictures.setAlignment(Pos.TOP_CENTER);

        SplitPane root = new SplitPane(new HBox(new VBox(userGuideText),
                new HBox(new VBox(droneInfoText, takeOffButton, batteryButton, stopButton)),
                new VBox(buttonInfoText)),

                //The lower part of the GUI and styling for the GUI
                new HBox(new VBox(mapHeader, mapPictures), new HBox(new VBox(videoHeader, streamView))));

        //Sets the orientation of the SplitPane class to be vertical instead of the default horizontal
        root.setOrientation(Orientation.VERTICAL);

        Scene scene = new Scene(root, 1000, 750);

        //Method for the scene to take keyboard inputs
        scene.setOnKeyPressed(event -> {
            if (!connected) return;
            String keyText = event.getText();

            //Emergency always works while a path is flown
            if (keyText.equals("x")) {
                IO.println("You just pressed X");
                drone.emergency();
                flying = false;
                return;
            }

            //Method for the scene to take keyboard inputs
            if (keyText.equals("w")) {
                IO.println("You just pressed W");
                drone.goForward(40);
            }
            if (keyText.equals("a")) {
                IO.println("You just pressed A");
                drone.goLeft(40);
            }
            if (keyText.equals("d")) {
                IO.println("You just pressed D");
                drone.goRight(40);
            }
            if (keyText.equals("s")) {
                IO.println("You just pressed S");
                drone.goBackwards(40);
            }

            if (keyText.equals("o")) {
                IO.println("You just pressed O");
                drone.goUp(20);
            }

            if (keyText.equals("l")) {
                IO.println("You just pressed L");
                drone.goDown(20);
            }

            if (keyText.equals("q")) {
                IO.println("You just pressed Q");
                drone.rotateCounterClockwise(90);
            }
            if (keyText.equals("e")) {
                IO.println("You just pressed e");
                drone.rotateClockwise(90);
            }
        });
        //Disables button if drone is not connected
        takeOffButton.setDisable(!connected);
        stopButton.setDisable(!connected);
        batteryButton.setDisable(!connected);
        streamButton.setDisable(!connected);
        cameraCalibrationButton.setDisable(!connected);
        PathToID0.setDisable(!connected);
        PathToID1.setDisable(!connected);
        PathToID2.setDisable(!connected);
        stage.setTitle("Manual Drone Control");
        stage.setScene(scene);
        stage.show();
    }

    //Updates the drone info box with the battery level and run time. Run time is called every second
    private void updateDroneInfo() {
        Duration elapsed = Duration.between(startTime, Instant.now());

        String session = elapsed.toHours() + " h " + elapsed.toMinutesPart() + " min " + elapsed.toSecondsPart() + " s";
        droneInfoText.setText("DRONE INFO\n" +
                "BATTERY: " + batteryText +
                "\nCURRENT SESSIONS:\n" + session);
    }

    //Loads picture from the map images folder by its name and shows it in map view
    private void showMap(String name) {
        File mapFile = new File("Map images", name + ".png");

        if (mapFile.exists()) {
            Image image = new Image(mapFile.toURI().toString());
            Platform.runLater(() -> mapView.setImage(image));
        } else {
            System.out.println("Map image not found: " + mapFile.getAbsolutePath());
        }
    }

    //Shows the default map picture when program launches
    private void loadMap() {
        showMap("DefaultMap");
    }

    public static void main(String[] args) {

        launch();
    }
}
