package ets2painelweb.keys;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;

public final class LocalNetworkAddresses {

    private LocalNetworkAddresses() {}

    public static boolean isLocalNetwork(String address) {
        if (address == null || address.isBlank()) return false;
        String literal = address.trim();
        if (literal.startsWith("[") && literal.endsWith("]")) literal = literal.substring(1, literal.length() - 1);
        if (!looksLikeIpLiteral(literal)) return false;
        try {
            return isLocalNetwork(InetAddress.getByName(literal));
        } catch (UnknownHostException e) {
            return false;
        }
    }

    public static boolean isLocalNetwork(InetAddress ip) {
        if (ip == null) return false;
        if (ip.isLoopbackAddress()) return true;
        byte[] bytes = ip.getAddress();
        if (ip instanceof Inet6Address) {
            if (bytes.length == 16 && isIpv4MappedIpv6(bytes)) {
                bytes = new byte[]{bytes[12], bytes[13], bytes[14], bytes[15]};
            } else {
                return false;
            }
        } else if (!(ip instanceof Inet4Address)) {
            return false;
        }
        int first = bytes[0] & 0xFF, second = bytes[1] & 0xFF;
        return first == 10 || first == 127
                || (first == 172 && second >= 16 && second <= 31)
                || (first == 192 && second == 168);
    }

    private static boolean looksLikeIpLiteral(String text) {
        return text.matches("[0-9a-fA-F:.%]+");
    }

    private static boolean isIpv4MappedIpv6(byte[] bytes) {
        for (int i = 0; i < 10; i++) if (bytes[i] != 0) return false;
        return (bytes[10] & 0xFF) == 0xFF && (bytes[11] & 0xFF) == 0xFF;
    }
}
