package com.wfdtest.app;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class ReceiverDeviceTest {
    @Test public void usesRootStarterOnHy300WhereShellLacksWfdPermission() {
        assertEquals("su 0 /data/lib/libshizuku.so",
                ReceiverDevice.starterCommand("rk3326_sgo", "/data/lib/libshizuku.so"));
    }

    @Test public void keepsShellStarterForOtherDevices() {
        assertEquals("/data/lib/libshizuku.so",
                ReceiverDevice.starterCommand("other", "/data/lib/libshizuku.so"));
    }

    @Test public void identifiesHy300InDexDiscovery() {
        assertEquals("Receptor DeX HY300", ReceiverDevice.name("rk3326_sgo"));
    }

    @Test public void usesGenericNameForOtherDevices() {
        assertEquals("Receptor DeX", ReceiverDevice.name("other"));
    }
}
