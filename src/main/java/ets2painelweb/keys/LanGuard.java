package ets2painelweb.keys;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;

/** Aceita somente enderecos da rede local (127.x, 10.x, 172.16-31.x, 192.168.x). */
public final class LanGuard {

    private LanGuard() {}

    public static boolean isLocal(String address) {
        if (address == null || address.isBlank()) return false;
        String a = address.trim();
        if (a.startsWith("[") && a.endsWith("]")) a = a.substring(1, a.length() - 1);
        // so aceita literais IP (nunca resolve nomes)
        if (!a.matches("[0-9a-fA-F:.%]+") ) return false;
        try {
            return isLocal(InetAddress.getByName(a));
        } catch (UnknownHostException e) {
            return false;
        }
    }

    public static boolean isLocal(InetAddress ip) {
        if (ip == null) return false;
        if (ip.isLoopbackAddress()) return true;
        byte[] b = ip.getAddress();
        if (ip instanceof Inet6Address) {
            // IPv4 mapeado em IPv6 (::ffff:a.b.c.d)
            if (b.length == 16 && isMapped(b)) {
                b = new byte[]{b[12], b[13], b[14], b[15]};
            } else {
                return false;
            }
        } else if (!(ip instanceof Inet4Address)) {
            return false;
        }
        int b0 = b[0] & 0xFF, b1 = b[1] & 0xFF;
        return b0 == 10 || b0 == 127
                || (b0 == 172 && b1 >= 16 && b1 <= 31)
                || (b0 == 192 && b1 == 168);
    }

    private static boolean isMapped(byte[] b) {
        for (int i = 0; i < 10; i++) if (b[i] != 0) return false;
        return (b[10] & 0xFF) == 0xFF && (b[11] & 0xFF) == 0xFF;
    }
}
