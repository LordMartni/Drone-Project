package com.example.dronegui;

import org.opencv.core.Mat;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.objdetect.Dictionary;
import org.opencv.objdetect.Objdetect;

import java.io.File;

public class markerGenerator {

    //Gets predefined dictionary from openCV library
    Dictionary dictionary = Objdetect.getPredefinedDictionary(Objdetect.DICT_4X4_50);
    public Mat marker = new Mat();

    //Prints information about the selected predefined dictionary
    public void getMarkerInformation() {
        System.out.println(dictionary);
        System.out.println(dictionary.get_markerSize());
        System.out.println(dictionary.get_bytesList());
    }

    //Generates all markers in the predefined library and makes a folder on the user desktop to place them in
    public void generateMarker(int sidePixels, int borderBits) {
        for (int markerID = 0; markerID < 50; markerID++) {
            dictionary.generateImageMarker(markerID, sidePixels, marker, borderBits);
            File markerFolder = new File("ArUcoMarkersFolder");
            markerFolder.mkdirs();
            String filePath = new File(markerFolder, "ArucoMarkerID " + markerID + ".jpg").getAbsolutePath();
            Imgcodecs.imwrite(filePath, marker);
            marker.release();
        }
    }
}





