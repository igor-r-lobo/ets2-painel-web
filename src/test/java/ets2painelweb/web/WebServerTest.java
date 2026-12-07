package ets2painelweb.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import ets2painelweb.config.AppConfig;
import ets2painelweb.keys.KeyActionWhitelist;
import ets2painelweb.keys.KeySender;
import ets2painelweb.keys.GameKeyPressService;
import ets2painelweb.telemetry.TelemetryJsonSource;
import io.javalin.testtools.JavalinTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class WebServerTest {

    private static final ObjectMapper JSON = new ObjectMapper();

    @TempDir
    Path home;

    String foreground = "eurotrucks2";
    int presses;

    WebServer server;

    @BeforeEach
    void setUp() throws IOException {
        Path html = home.resolve("html");
        Files.createDirectories(html.resolve("skins/teste"));
        Files.writeString(html.resolve("index.html"), "<p>versao %SERVER_VERSION%</p>");
        Files.writeString(html.resolve("skins/teste/config.json"),
                "{\"comments\":[],\"config\":{\"name\":\"teste\",\"title\":\"Teste\",\"width\":100,\"height\":50}}");
        Files.writeString(html.resolve("skins/teste/dashboard.css"), "body{}");
        Files.writeString(home.resolve("segredo.txt"), "nao pode sair");
        Files.writeString(home.resolve("Ets2TestTelemetry.json"), "{\"game\":{\"connected\":true}}");

        Properties p = new Properties();
        p.setProperty("UseTestTelemetry", "true");
        AppConfig config = AppConfig.fromProperties(home, p);
        KeySender sender = new KeySender() {
            @Override public void pressAndRelease(int scancode, int holdMs, int pauseAfterReleaseMs) { presses++; }
            @Override public String foregroundProcessNameLowercaseWithoutExe() { return foreground; }
        };
        GameKeyPressService keys = new GameKeyPressService(KeyActionWhitelist.defaults(), sender, config);
        server = new WebServer(config.htmlDir(), new TelemetryJsonSource(config), keys, "9.9.9");
    }

    @Test
    void indexComVersao() {
        JavalinTest.test(server.javalinForTests(), (s, c) -> {
            var r = c.get("/");
            assertEquals(200, r.code());
            assertEquals("<p>versao 9.9.9</p>", r.body().string());
        });
    }

    @Test
    void listaDeSkins() {
        JavalinTest.test(server.javalinForTests(), (s, c) -> {
            JsonNode n = JSON.readTree(c.get("/config.json").body().string());
            assertEquals("teste", n.at("/skins/0/name").asText());
            assertEquals(1, n.get("skins").size());
        });
    }

    @Test
    void arquivosEstaticosSemSairDaPasta() {
        JavalinTest.test(server.javalinForTests(), (s, c) -> {
            var css = c.get("/skins/teste/dashboard.css");
            assertEquals(200, css.code());
            assertTrue(css.header("Content-Type").startsWith("text/css"));
            assertEquals(404, c.get("/skins/../../segredo.txt").code());
            assertEquals(404, c.get("/skins/%2e%2e/%2e%2e/segredo.txt").code());
            assertEquals(404, c.get("/nao-existe.js").code());
        });
    }

    @Test
    void telemetriaDoArquivoDeTeste() {
        JavalinTest.test(server.javalinForTests(), (s, c) -> {
            var r = c.get(WebServer.TELEMETRY_PATH);
            assertEquals(200, r.code());
            assertTrue(JSON.readTree(r.body().string()).at("/game/connected").asBoolean());
            assertEquals(200, c.post(WebServer.TELEMETRY_PATH).code());
        });
    }

    @Test
    void botoes() {
        JavalinTest.test(server.javalinForTests(), (s, c) -> {
            JsonNode ping = JSON.readTree(c.get("/api/keys/ping").body().string());
            assertTrue(ping.get("ok").asBoolean());
            assertTrue(ping.get("jogoEmFoco").asBoolean());

            assertEquals(200, c.get("/api/keys/hazard").code());
            assertEquals(1, presses);
            assertEquals(404, c.get("/api/keys/rm-rf").code());

            foreground = "explorer";
            var r = c.get("/api/keys/hazard");
            assertEquals(409, r.code());
            assertFalse(JSON.readTree(r.body().string()).get("ok").asBoolean());
            assertEquals(1, presses);

            assertEquals(404, c.get("/api/outra-coisa").code());
        });
    }
}
