package com.wfdtest.app;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;

final class PeerAddresses {
    private PeerAddresses() {}

    static List<String> fromArp(List<String> lines, String iface) {
        LinkedHashSet<String> peers = new LinkedHashSet<>();
        for (String line : lines) {
            String[] columns = line.trim().split("\\s+");
            if (columns.length != 6 || !columns[5].equals(iface)) continue;
            try {
                if ((Integer.decode(columns[2]) & 2) != 0 && prefix(columns[0]) != null) {
                    peers.add(columns[0]);
                }
            } catch (NumberFormatException ignored) {
                // The header and unresolved entries are not peers.
            }
        }
        return new ArrayList<>(peers);
    }

    static List<String> preferred(boolean owner, String ownerAddress, List<String> neighbors) {
        return preferred(owner, ownerAddress, neighbors, null);
    }

    static List<String> preferred(boolean owner, String ownerAddress, List<String> neighbors, String lastPeer) {
        String prefix = prefix(ownerAddress);
        if (prefix == null) return Collections.emptyList();
        if (!owner) return Collections.singletonList(ownerAddress);
        LinkedHashSet<String> peers = new LinkedHashSet<>();
        for (String neighbor : neighbors) {
            if (!ownerAddress.equals(neighbor) && prefix.equals(prefix(neighbor))) peers.add(neighbor);
        }
        if (!ownerAddress.equals(lastPeer) && prefix.equals(prefix(lastPeer))) peers.add(lastPeer);
        return new ArrayList<>(peers);
    }

    static List<String> fallback(String ownerAddress) {
        List<String> addresses = new ArrayList<>();
        String prefix = prefix(ownerAddress);
        if (prefix == null) return addresses;
        for (int i = 90; i <= 99; i++) addresses.add(prefix + i);
        for (int i = 1; i <= 254; i++) if (i < 90 || i > 99) addresses.add(prefix + i);
        addresses.remove(ownerAddress);
        return addresses;
    }

    private static String prefix(String address) {
        if (address == null) return null;
        String[] parts = address.split("\\.", -1);
        if (parts.length != 4) return null;
        for (String part : parts) {
            try {
                int value = Integer.parseInt(part);
                if (value < 0 || value > 255) return null;
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return parts[0] + "." + parts[1] + "." + parts[2] + ".";
    }
}
