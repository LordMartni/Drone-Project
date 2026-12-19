package com.example.dronegui;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CameraCalibrationTest {

    @TempDir
    Path folder;

    @BeforeAll
    static void loadOpenCv() {
        System.load(new File("native/opencv_java4130.dll").getAbsolutePath());
    }

    private String makeFile(String... lines) throws IOException {
        Path file = folder.resolve("calibration.txt");
        try (PrintWriter pw = new PrintWriter(file.toString())) {
            for (int i = 0; i < lines.length; i++) {
                pw.println(lines[i]);
            }
        }
        return file.toString();
    }

    private static final String distortionCoeff = "0.1021208867169761 -1.2624293596186407 0.014430825863106138 -0.004705251603555888 3.7525237534981337";

    //Equivalence tests
    @Test
    void validNumbers() throws IOException {
        String path = makeFile("922.9001501414657 0.0 452.1912124024569 0.0 924.5094522257812 416.75582667420207 0.0 0.0 1.0", distortionCoeff);
        assertTrue(new markerPoseEstimation().loadCalibration(path));
    }

    @Test
    void invalidNumbers() throws IOException {
        String path = makeFile("a b c d e f g h i", distortionCoeff);
        assertFalse(new markerPoseEstimation().loadCalibration(path));
    }

    //Boundary tests
    @Test
    void lowerBoundary() throws IOException {
        String eight = makeFile("1 0 320 0 1 240 0 0 ", distortionCoeff);
        assertFalse(new markerPoseEstimation().loadCalibration(eight));

        String nine = makeFile("1 0 320 0 1 240 0 0 1", distortionCoeff);
        assertTrue(new markerPoseEstimation().loadCalibration(nine));
    }

    @Test
    void upperBoundary() throws IOException {
        String nine = makeFile("1 0 320 0 1 240 0 0 1", distortionCoeff);
        assertTrue(new markerPoseEstimation().loadCalibration(nine));

        String ten = makeFile("1 0 320 0 1 240 0 0 1 7", distortionCoeff);
        assertTrue(new markerPoseEstimation().loadCalibration(ten));
    }
}