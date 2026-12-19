package com.example.dronegui;

public class PathChecker {

    public static final double poseEstimationMinimumDistance  = 100;

    public static boolean canStartPath(int seenId, int requiredId, double distanceCm) {
        return seenId == requiredId && distanceCm >= 0 && distanceCm <= poseEstimationMinimumDistance ;
    }
}
