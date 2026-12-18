package com.wfdtest.app;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

final class AdbPorts {
    private AdbPorts() {}

    static List<Integer> candidates(String running, String persistent, String device) {
        Set<Integer> ports = new LinkedHashSet<>();
        addPort(ports, running);
        addPort(ports, persistent);
        // HY300 firmware exposes adbd on 3268 even if its properties are hidden from apps.
        if (ReceiverDevice.isHy300(device)) ports.add(3268);
        ports.add(5555);
        return new ArrayList<>(ports);
    }

    private static void addPort(Set<Integer> ports, String value) {
        if (value == null) return;
        try {
            int port = Integer.parseInt(value.trim());
            if (port > 0 && port <= 65535) ports.add(port);
        } catch (NumberFormatException ignored) {
            // An unset property or a non-numeric value does not identify a TCP port.
        }
    }
}
