package com.wfdtest.app;

final class ReceiverDevice {
    private ReceiverDevice() {}

    static boolean isHy300(String device) {
        return "rk3326_sgo".equals(device);
    }

    static String starterCommand(String device, String starter) {
        return isHy300(device) ? "su 0 " + starter : starter;
    }

    static String name(String device) {
        return isHy300(device) ? "Receptor DeX HY300" : "Receptor DeX";
    }
}
