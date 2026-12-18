package com.wfdtest.app;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;

public class AdbPortsTest {
    @Test public void prefersRunningAdbdToPersistentConfiguration() {
        assertEquals(Arrays.asList(3268, 7777, 5555),
                AdbPorts.candidates("3268", "7777", "other"));
    }

    @Test public void recognizesHy300WhenAppCannotReadSystemProperties() {
        assertEquals(Arrays.asList(3268, 5555),
                AdbPorts.candidates("", "", "rk3326_sgo"));
    }

    @Test public void ignoresInvalidPortsAndKeepsDefaultForOtherDevices() {
        assertEquals(Collections.singletonList(5555),
                AdbPorts.candidates("-1", "65536", "other"));
    }

    @Test public void acceptsWhitespaceAndDoesNotRepeatPorts() {
        assertEquals(Arrays.asList(5555, 3268),
                AdbPorts.candidates(" 5555 ", "5555", "rk3326_sgo"));
    }
}
