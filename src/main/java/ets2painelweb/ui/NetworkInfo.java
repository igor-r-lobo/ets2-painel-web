package ets2painelweb.ui;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Interfaces de rede ativas com IPv4 (port de NetworkHelper.cs). */
public record NetworkInfo(String id, String name, String ip) {

    @Override
    public String toString() {
        return name + "  (" + ip + ")";
    }

    public static List<NetworkInfo> active() {
        List<NetworkInfo> out = new ArrayList<>();
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback()) continue;
                for (InetAddress a : Collections.list(ni.getInetAddresses())) {
                    if (a instanceof Inet4Address && !a.isLinkLocalAddress()) {
                        out.add(new NetworkInfo(ni.getName(), ni.getDisplayName(), a.getHostAddress()));
                        break;
                    }
                }
            }
        } catch (SocketException ignored) {
        }
        // interfaces de rede local primeiro (192.168 / 10 / 172.16-31)
        out.sort((x, y) -> Boolean.compare(!ets2painelweb.keys.LanGuard.isLocal(x.ip()), !ets2painelweb.keys.LanGuard.isLocal(y.ip())));
        if (out.isEmpty()) out.add(new NetworkInfo("lo", "Somente este PC", "127.0.0.1"));
        return out;
    }
}
