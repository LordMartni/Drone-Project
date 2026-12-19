package com.example.dronegui;

import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

import org.opencv.core.Point;
import org.opencv.core.Scalar;
import org.opencv.imgproc.Imgproc;

import org.opencv.calib3d.Calib3d;
import org.opencv.core.Mat;
import org.opencv.core.MatOfPoint3f;
import org.opencv.core.Point3;
import org.opencv.core.Size;
import org.opencv.highgui.HighGui;
import org.opencv.objdetect.CharucoBoard;
import org.opencv.objdetect.CharucoDetector;
import org.opencv.objdetect.Dictionary;
import org.opencv.objdetect.Objdetect;
import org.opencv.videoio.VideoCapture;
import org.opencv.videoio.Videoio;


public class CameraCalibration {

    public Integer allImagePointsMax = 15;

    public void CamCalibration(TelloDrone drone) {

        //Measurements from printed CharucoBoard
        int height = 8;
        int width = 6;
        float squareLength = 0.011f;
        float markerLength = 0.006f;

        //Creates values to use for detection of physical CharucoBoard
        Dictionary dictionary = Objdetect.getPredefinedDictionary(Objdetect.DICT_4X4_50);
        CharucoBoard CharucoBoard = new CharucoBoard(new Size(width, height), squareLength, markerLength, dictionary);
        CharucoBoard.setLegacyPattern(true);
        CharucoDetector charucoDetector = new CharucoDetector(CharucoBoard);

        //Creates arrays for corners and points on CharucoBoard
        Point3[] boardCorners = CharucoBoard.getChessboardCorners().toArray();
        List<Mat> allImagePoints = new ArrayList<>();
        List<Mat> allObjectPoints = new ArrayList<>();
        Size imageSize = null;
        Mat frame = new Mat();

        drone.streamOn();
        VideoCapture capture = new VideoCapture("udp://0.0.0.0:11111", Videoio.CAP_FFMPEG);

        //Checks if video opens
        if (capture.isOpened()) {
            System.out.println("Video opened");
        } else {
            System.out.println("Video capture not opened");
            return;
        }

        //Keeps reading the drone stream and only stores newest frame of output instead of queuing older frames and is also synchronized for the latest frame to prevent two threads from colliding
        Mat latestFrame = new Mat();
        boolean[] running = {true};
        Thread reader = new Thread(() -> {
            Mat incomingFrame = new Mat();
            while (running[0]) {
                if (capture.read(incomingFrame) && !incomingFrame.empty()) {
                    synchronized (latestFrame) {
                        incomingFrame.copyTo(latestFrame);
                    }
                }
            }
        });
        reader.setDaemon(true);
        reader.start();

        //While loop for when camera is turned on
        while (true) {
            synchronized (latestFrame) {
                latestFrame.copyTo(frame);
            }
            if (frame.empty()) {
                try {
                    Thread.sleep(10);
                } catch (InterruptedException e) {
                }
                continue;
            }
            imageSize = frame.size();

            //Creates values to use for detection of camera output of CharucoBoard
            Mat currentCharucoCorners = new Mat();
            Mat currentCharucoIds = new Mat();
            List<Mat> markerCorners = new ArrayList<>();
            Mat markerIds = new Mat();
            Mat display = frame.clone();
            charucoDetector.detectBoard(frame, currentCharucoCorners, currentCharucoIds, markerCorners, markerIds);

            //If statements to drawn on camera display for visualization
            if (!markerIds.empty()) {
                Objdetect.drawDetectedMarkers(display, markerCorners, markerIds);
            }
            if (!currentCharucoIds.empty()) {
                Objdetect.drawDetectedCornersCharuco(display, currentCharucoCorners, currentCharucoIds);
            }

            Imgproc.putText(display, "Markers: " + markerIds.total() + "  Corners: " + currentCharucoCorners.total(),
                    new Point(10, 30),
                    Imgproc.FONT_HERSHEY_SIMPLEX, 1,
                    new Scalar(255, 255, 255), 2);

            Imgproc.putText(display, "Captured: " + allImagePoints.size() + "/" + allImagePointsMax,
                    new Point(10, 60),
                    Imgproc.FONT_HERSHEY_SIMPLEX, 1,
                    new Scalar(255, 255, 255), 2);

            //Creates program launcher for camera
            HighGui.imshow("Frame", display);
            int key = HighGui.waitKey(1) & 0xFF;

            if (key != 255) {
                System.out.println("Key pressed: " + key);
            }

            boolean capturePressed = (key == 'c' || key == 'C');
            if (capturePressed) {
                System.out.println("Capture pressed");
                System.out.println("Markers: " + markerIds.total());
                System.out.println("Corners: " + currentCharucoCorners.total());
            }

            //If statement to capture CharucoBoards ids and corner and whether it should calibrate camera matrix and distortion coefficients
            if ((key == 'c' || key == 'C') && currentCharucoCorners.total() >= 6) {
                int detectedCorners = (int) currentCharucoCorners.total();
                int[] detectedIds = new int[detectedCorners];

                currentCharucoIds.get(0, 0, detectedIds);
                Point3[] objectPoints = new Point3[detectedCorners];
                for (int i = 0; i < detectedCorners; i++) objectPoints[i] = boardCorners[detectedIds[i]];

                allImagePoints.add(currentCharucoCorners);
                allObjectPoints.add(new MatOfPoint3f(objectPoints));
                System.out.println("Captured frame " + allImagePoints.size());
            }
            // The 27 key is escape
            if (key == 27) break;
        }
        running[0] = false;
        try {
            reader.join(1000);
        } catch (InterruptedException e) {
        }
        capture.release();
        drone.streamOff();
        HighGui.destroyAllWindows();

        //If statement to tell if the capture CharucoBoards ids and corner is not sufficient
        if (imageSize == null || allImagePoints.size() < allImagePointsMax) {
            System.out.println("\nInsignificant amount of pictures " + "\nAmount of images captured: " + allImagePoints.size() + "\nAmount needed: " + (allImagePointsMax - allImagePoints.size()));
            return;
        }

        //Calibrate the camera matrix and distortion coefficients of the camera
        Mat cameraMat = new Mat();
        Mat distCoefficient = new Mat();

        double cameraCalibrationDifference = Calib3d.calibrateCamera(allObjectPoints, allImagePoints, imageSize, cameraMat, distCoefficient, new ArrayList<>(), new ArrayList<>());
        System.out.println("camera calibrations difference result: " + cameraCalibrationDifference + " images");
        System.out.println("Camera matrix dump" + cameraMat.dump());
        System.out.println("Distortion coefficients dump" + distCoefficient.dump());
        System.out.println("Width: " + imageSize.width + "  Height: " + imageSize.height);

        //Creates an empty array of 9 since camera matrix values are 3x3 and a conversion from long to int for the distCoeff array
        double[] c = new double[9];
        double[] d = new double[(int) distCoefficient.total()];

        cameraMat.get(0, 0, c);
        distCoefficient.get(0, 0, d);

        //Try to print to a text document
        try (PrintWriter pw = new PrintWriter("calibration.txt")) {

            //Creates an instance of stringbuilder to store multiple strings in it and write value and space to it with append
            StringBuilder sc = new StringBuilder();
            for (int i = 0; i < c.length; i++) {
                double v = c[i];
                sc.append(v);
                sc.append(" ");
            }

            StringBuilder sd = new StringBuilder();
            for (int i = 0; i < d.length; i++) {
                double v = d[i];
                sd.append(v);
                sd.append(" ");
            }

            pw.println(sc.toString().trim());
            pw.println(sd.toString().trim());

        } catch (java.io.IOException e) {
            System.out.println("Could not write calibration: " + e.getMessage());
        }
    }
}
