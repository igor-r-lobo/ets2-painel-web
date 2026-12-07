package ets2painelweb.keys;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class KeysTest {

    static final class FakeSender implements KeySender {
        final List<Integer> pressed = new ArrayList<>();
        String foreground = "eurotrucks2";
        @Override public void pressAndRelease(int scancode, int holdMs, int pauseAfterReleaseMs) { pressed.add(scancode); }
        @Override public String foregroundProcessNameLowercaseWithoutExe() { return foreground; }
    }

    @Test
    void redeLocal() {
        assertTrue(LocalNetworkAddresses.isLocalNetwork("127.0.0.1"));
        assertTrue(LocalNetworkAddresses.isLocalNetwork("192.168.0.10"));
        assertTrue(LocalNetworkAddresses.isLocalNetwork("10.1.2.3"));
        assertTrue(LocalNetworkAddresses.isLocalNetwork("172.16.0.1"));
        assertTrue(LocalNetworkAddresses.isLocalNetwork("172.31.255.1"));
        assertTrue(LocalNetworkAddresses.isLocalNetwork("::1"));
        assertTrue(LocalNetworkAddresses.isLocalNetwork("::ffff:192.168.1.5"));
        assertFalse(LocalNetworkAddresses.isLocalNetwork("172.32.0.1"));
        assertFalse(LocalNetworkAddresses.isLocalNetwork("8.8.8.8"));
        assertFalse(LocalNetworkAddresses.isLocalNetwork("2001:db8::1"));
        assertFalse(LocalNetworkAddresses.isLocalNetwork("exemplo.com"));
        assertFalse(LocalNetworkAddresses.isLocalNetwork(""));
        assertFalse(LocalNetworkAddresses.isLocalNetwork((String) null));
    }

    @Test
    void mapaPadraoComAsTeclasDoJogo() {
        KeyActionWhitelist m = KeyActionWhitelist.defaults();
        assertEquals(0x39, m.find("parkbrake").orElseThrow().scancode());
        assertEquals(0x1C, m.find("OK").orElseThrow().scancode());
        assertTrue(m.find("format-c").isEmpty());
        assertEquals(8, m.all().size());
    }

    @Test
    void carregaKeysJson(@TempDir Path dir) throws IOException {
        Path f = dir.resolve("keys.json");
        Files.writeString(f, "{\"acoes\":{\"hazard\":{\"scancode\":\"0x22\",\"tecla\":\"G\"}}}");
        KeyActionWhitelist m = KeyActionWhitelist.load(f);
        assertEquals(0x22, m.find("hazard").orElseThrow().scancode());
        assertTrue(m.find("parkbrake").isEmpty());
        Files.writeString(f, "{\"acoes\":{\"hazard\":{\"scancode\":\"xyz\"}}}");
        assertThrows(IOException.class, () -> KeyActionWhitelist.load(f));
        assertEquals(8, KeyActionWhitelist.load(dir.resolve("nao-existe.json")).all().size());
    }

    @Test
    void regrasDoServico() {
        FakeSender s = new FakeSender();
        GameKeyPressService k = new GameKeyPressService(KeyActionWhitelist.defaults(), s, true, false, 0, 0);
        assertEquals(GameKeyPressService.Result.OK, k.pressIfAllowed("hazard", "192.168.0.20"));
        assertEquals(List.of(0x21), s.pressed);
        assertEquals(GameKeyPressService.Result.FORBIDDEN, k.pressIfAllowed("hazard", "8.8.8.8"));
        assertEquals(GameKeyPressService.Result.UNKNOWN_ACTION, k.pressIfAllowed("del", "127.0.0.1"));
        s.foreground = "chrome";
        assertEquals(GameKeyPressService.Result.GAME_NOT_FOCUSED, k.pressIfAllowed("hazard", "127.0.0.1"));
        s.foreground = "amtrucks";
        assertEquals(GameKeyPressService.Result.OK, k.pressIfAllowed("parkbrake", "127.0.0.1"));
        assertEquals(List.of(0x21, 0x39), s.pressed);
    }

    @Test
    void modoQualquerJanela() {
        FakeSender s = new FakeSender();
        s.foreground = "notepad";
        GameKeyPressService k = new GameKeyPressService(KeyActionWhitelist.defaults(), s, false, true, 0, 0);
        assertEquals(GameKeyPressService.Result.OK, k.pressIfAllowed("ok", "8.8.8.8"));
    }
}
