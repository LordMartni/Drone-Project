package com.example.dronegui;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import org.opencv.calib3d.Calib3d;
import org.opencv.core.Core;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.MatOfDouble;
import org.opencv.core.MatOfPoint2f;
import org.opencv.core.MatOfPoint3f;
import org.opencv.core.Point;
import org.opencv.core.Point3;
import org.opencv.core.Scalar;
import org.opencv.highgui.HighGui;
import org.opencv.imgproc.Imgproc;
import org.opencv.objdetect.ArucoDetector;
import org.opencv.objdetect.DetectorParameters;
import org.opencv.objdetect.Dictionary;
import org.opencv.objdetect.Objdetect;
import org.opencv.videoio.VideoCapture;

public class markerPoseEstimation {

    // Length of an Aruco marker side
    private static final float arucoMarkerSideLength = 0.106f;

    private Mat cameraMatrix;
    private MatOfDouble distCoeffs;
    private ArucoDetector detector;
    private MatOfPoint3f objPoints;

    //The id of the marker seen in the latest frame, -1 if no marker is seen
    private volatile int seenId = -1;

    //The distance in cm to that marker, -1 if it is not known
    private volatile double seenDistanceCm = -1;

    public int getSeenId() {
        return seenId;
    }

    public double getSeenDistanceCm() {
        return seenDistanceCm;
    }

    //Looks for defined filename "calibration.txt" in the project working directory
    boolean loadCalibration(String path) {
        //Tries to make array of calibration.txt cameramatrix and distcoeff values
        try {
            List<String> lines = Files.readAllLines(Paths.get(path));
            String[] cameraMatrixText = lines.get(0).trim().split("\\s+");
            String[] distCoeffsText = lines.get(1).trim().split("\\s+");

            //i / 3 is the horizontal row of the cameramatrix and the i % 3 is the vertical row.
            cameraMatrix = new Mat(3, 3, CvType.CV_64F);
            for (int i = 0; i < 9; i++) cameraMatrix.put(i / 3, i % 3, Double.parseDouble(cameraMatrixText[i]));

            //Conversion of strings from calibration.txt into doubles for java to read
            double[] distCoeffsValues = new double[distCoeffsText.length];
            for (int i = 0; i < distCoeffsText.length; i++) distCoeffsValues[i] = Double.parseDouble(distCoeffsText[i]);
            distCoeffs = new MatOfDouble(distCoeffsValues);
            return true;

        } catch (IOException e) {
            // File is missing or it could not be read
            System.out.println("Could not read calibration file: " + e.getMessage());
            return false;

        } catch (RuntimeException e) {
            // File does exist but the content  of it is wrong
            System.out.println("Calibration file has invalid content: " + e.getMessage());
            return false;
        }
    }

    //Loads calibration.txt and sets up detector before the stream starts
    public boolean prepare() {
        if (!loadCalibration("calibration.txt")) return false;

        detector = new ArucoDetector(Objdetect.getPredefinedDictionary(Objdetect.DICT_4X4_50), new DetectorParameters());

        double halfSideLength = arucoMarkerSideLength / 2.0;
        objPoints = new MatOfPoint3f(
                new Point3(-halfSideLength, halfSideLength, 0),
                new Point3(halfSideLength, halfSideLength, 0),
                new Point3(halfSideLength, -halfSideLength, 0),
                new Point3(-halfSideLength, -halfSideLength, 0));
        return true;
    }

    //Detects and draws markers on video output frames
    public void processFrame(Mat frame) {
        List<Mat> markerCorners = new ArrayList<>();
        Mat markerIds = new Mat();
        detector.detectMarkers(frame, markerCorners, markerIds);

        //Saves the first marker id in the frame so the path code can use it
        if (markerIds.empty()) seenId = -1;
        else seenId = (int) markerIds.get(0, 0)[0];
        seenDistanceCm = -1;

        if (!markerIds.empty()) {
            Objdetect.drawDetectedMarkers(frame, markerCorners, markerIds);

            for (int i = 0; i < markerCorners.size(); i++) {
                float[] cornerValues = new float[8];
                markerCorners.get(i).get(0, 0, cornerValues);

                //Uses four corners for the selected solvePnP (top left, top right, bottom right, bottom left)
                MatOfPoint2f imagePoints = new MatOfPoint2f(
                        new Point(cornerValues[0], cornerValues[1]),
                        new Point(cornerValues[2], cornerValues[3]),
                        new Point(cornerValues[4], cornerValues[5]),
                        new Point(cornerValues[6], cornerValues[7]));
                Mat rotationVector = new Mat();
                Mat translationVector = new Mat();

                //Estimates the marker pose with the real marker corners to where they appear in the drones image using the camera calibration and vectors.
                if (Calib3d.solvePnP(objPoints, imagePoints, cameraMatrix, distCoeffs,
                        rotationVector, translationVector, false, Calib3d.SOLVEPNP_IPPE_SQUARE)) {
                    double distance = Core.norm(translationVector);
                    if (i == 0) seenDistanceCm = distance * 100;
                    int id = (int) markerIds.get(i, 0)[0];

                    //Draws the three axes onto the marker. Also draws id and pose estimation for the user
                    Calib3d.drawFrameAxes(frame, cameraMatrix, distCoeffs, rotationVector, translationVector, arucoMarkerSideLength * 0.5f);
                    Imgproc.putText(frame, "ID: " + id + " Distance: " + String.format("%.2f", distance * 100) + " cm",
                            new Point(10, 30 + 30 * i),
                            Imgproc.FONT_HERSHEY_SIMPLEX, 1,
                            new Scalar(255, 255, 255), 2);
                }
                rotationVector.release();
                translationVector.release();
                imagePoints.release();
            }
        }
        markerIds.release();
        for (int i = 0; i < markerCorners.size(); i++) {
            Mat corner = markerCorners.get(i);
            corner.release();
        }
    }
}
