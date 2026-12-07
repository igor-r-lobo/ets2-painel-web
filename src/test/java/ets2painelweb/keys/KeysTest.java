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
        @Override public void press(int scancode, int pressMs, int releaseMs) { pressed.add(scancode); }
        @Override public String foregroundProcess() { return foreground; }
    }

    @Test
    void redeLocal() {
        assertTrue(LanGuard.isLocal("127.0.0.1"));
        assertTrue(LanGuard.isLocal("192.168.0.10"));
        assertTrue(LanGuard.isLocal("10.1.2.3"));
        assertTrue(LanGuard.isLocal("172.16.0.1"));
        assertTrue(LanGuard.isLocal("172.31.255.1"));
        assertTrue(LanGuard.isLocal("::1"));
        assertTrue(LanGuard.isLocal("::ffff:192.168.1.5"));
        assertFalse(LanGuard.isLocal("172.32.0.1"));
        assertFalse(LanGuard.isLocal("8.8.8.8"));
        assertFalse(LanGuard.isLocal("2001:db8::1"));
        assertFalse(LanGuard.isLocal("exemplo.com"));
        assertFalse(LanGuard.isLocal(""));
        assertFalse(LanGuard.isLocal((String) null));
    }

    @Test
    void mapaPadraoComAsTeclasDoJogo() {
        KeyMap m = KeyMap.defaults();
        assertEquals(0x39, m.find("parkbrake").orElseThrow().scancode());
        assertEquals(0x1C, m.find("OK").orElseThrow().scancode());
        assertTrue(m.find("format-c").isEmpty());
        assertEquals(8, m.all().size());
    }

    @Test
    void carregaKeysJson(@TempDir Path dir) throws IOException {
        Path f = dir.resolve("keys.json");
        Files.writeString(f, "{\"acoes\":{\"hazard\":{\"scancode\":\"0x22\",\"tecla\":\"G\"}}}");
        KeyMap m = KeyMap.load(f);
        assertEquals(0x22, m.find("hazard").orElseThrow().scancode());
        assertTrue(m.find("parkbrake").isEmpty());
        Files.writeString(f, "{\"acoes\":{\"hazard\":{\"scancode\":\"xyz\"}}}");
        assertThrows(IOException.class, () -> KeyMap.load(f));
        assertEquals(8, KeyMap.load(dir.resolve("nao-existe.json")).all().size());
    }

    @Test
    void regrasDoServico() {
        FakeSender s = new FakeSender();
        KeyService k = new KeyService(KeyMap.defaults(), s, true, false, 0, 0);
        assertEquals(KeyService.Result.OK, k.press("hazard", "192.168.0.20"));
        assertEquals(List.of(0x21), s.pressed);
        assertEquals(KeyService.Result.FORBIDDEN, k.press("hazard", "8.8.8.8"));
        assertEquals(KeyService.Result.UNKNOWN_ACTION, k.press("del", "127.0.0.1"));
        s.foreground = "chrome";
        assertEquals(KeyService.Result.GAME_NOT_FOCUSED, k.press("hazard", "127.0.0.1"));
        s.foreground = "amtrucks";
        assertEquals(KeyService.Result.OK, k.press("parkbrake", "127.0.0.1"));
        assertEquals(List.of(0x21, 0x39), s.pressed);
    }

    @Test
    void modoQualquerJanela() {
        FakeSender s = new FakeSender();
        s.foreground = "notepad";
        KeyService k = new KeyService(KeyMap.defaults(), s, false, true, 0, 0);
        assertEquals(KeyService.Result.OK, k.press("ok", "8.8.8.8"));
    }
}
