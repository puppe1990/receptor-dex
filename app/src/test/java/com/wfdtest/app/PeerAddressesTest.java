package com.wfdtest.app;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;

public class PeerAddressesTest {
    @Test public void readsOnlyResolvedNeighborsOnTheP2pInterface() {
        assertEquals(Collections.singletonList("192.168.49.135"), PeerAddresses.fromArp(Arrays.asList(
                "IP address HW type Flags HW address Mask Device",
                "192.168.49.135 0x1 0x2 2e:4c:c6:b1:91:05 * p2p-wlan0-3",
                "192.168.49.136 0x1 0x0 00:00:00:00:00:00 * p2p-wlan0-3",
                "192.168.15.1 0x1 0x2 44:89:6d:2d:2b:d0 * wlan0"), "p2p-wlan0-3"));
    }

    @Test public void dialsTheGroupOwnerDirectlyWhenThePhoneIsTheOwner() {
        assertEquals(Collections.singletonList("192.168.49.1"),
                PeerAddresses.preferred(false, "192.168.49.1", Collections.emptyList()));
    }

    @Test public void prioritizesResolvedPeersInTheActualGroupNetwork() {
        assertEquals(Collections.singletonList("192.168.49.135"),
                PeerAddresses.preferred(true, "192.168.49.1", Arrays.asList(
                        "192.168.49.135", "192.168.15.1", "192.168.49.1", "192.168.49.135")));
    }

    @Test public void fallbackUsesTheActualGroupSubnet() {
        assertEquals("192.168.17.90", PeerAddresses.fallback("192.168.17.1").get(0));
    }

    @Test public void prioritizesTheLastPeerWhileTheNewDhcpLeaseIsPending() {
        assertEquals(Collections.singletonList("192.168.49.135"),
                PeerAddresses.preferred(true, "192.168.49.1", Collections.emptyList(), "192.168.49.135"));
    }
}
