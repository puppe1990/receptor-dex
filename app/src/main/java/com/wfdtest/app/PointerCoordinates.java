package com.wfdtest.app;

final class PointerCoordinates {
    private PointerCoordinates() {}

    static int scale(float coordinate, int viewSize, int sourceSize) {
        if (viewSize <= 0 || sourceSize <= 0) return 0;
        return Math.max(0, Math.min(sourceSize - 1, Math.round(coordinate * sourceSize / viewSize)));
    }
}
