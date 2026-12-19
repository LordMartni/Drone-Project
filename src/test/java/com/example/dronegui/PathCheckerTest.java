package com.example.dronegui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PathCheckerTest {

    //Equivalence tests
    @Test
    void rightMarker() {
        assertTrue(PathChecker.canStartPath(1, 1, 20));
    }

    @Test
    void wrongMarker() {
        assertFalse(PathChecker.canStartPath(2, 1, 20));
    }

    @Test
    void noMarkerSeen() {
        assertFalse(PathChecker.canStartPath(-1, 1, 20));
    }

    @Test
    void markerTooFarAway() {
        assertFalse(PathChecker.canStartPath(1, 1, 100));
    }

    @Test
    void wrongDistance() {
        assertFalse(PathChecker.canStartPath(1, 1, -1));
    }

    //Boundary tests
    @Test
    void lowerBoundary() {
        assertFalse(PathChecker.canStartPath(1, 1, -0.1));
        assertTrue(PathChecker.canStartPath(1, 1, 0));
        assertTrue(PathChecker.canStartPath(1, 1, 0.1));
    }

    @Test
    void upperBoundary() {
        assertTrue(PathChecker.canStartPath(1, 1, 39.9));
        assertTrue(PathChecker.canStartPath(1, 1, 40));
        assertFalse(PathChecker.canStartPath(1, 1, 40.1));
    }
}
