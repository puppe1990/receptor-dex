package com.wfdtest.app;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class PointerCoordinatesTest {
    @Test public void scalesProjectorTapToFullHdSource() {
        assertEquals(210, PointerCoordinates.scale(140, 1280, 1920));
        assertEquals(336, PointerCoordinates.scale(224, 720, 1080));
    }

    @Test public void clampsPointerToSourceBounds() {
        assertEquals(0, PointerCoordinates.scale(-10, 1280, 1920));
        assertEquals(1919, PointerCoordinates.scale(1280, 1280, 1920));
    }

    @Test public void zeroSizeDoesNotProduceAnInvalidCoordinate() {
        assertEquals(0, PointerCoordinates.scale(42, 0, 1920));
    }
}
