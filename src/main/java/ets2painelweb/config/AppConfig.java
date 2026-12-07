package ets2painelweb.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Configuracao lida de config/app.properties (equivalente ao appSettings do
 * Ets2Telemetry.exe.config original).
 */
public final class AppConfig {

    private final Path home;
    private final int port;
    private final boolean useTestTelemetry;
    private final boolean keysLanOnly;
    private final boolean keysAnyWindow;
    private final int keyPressMs;
    private final int keyReleaseMs;
    private final String broadcastUrl;
    private final int broadcastRateSeconds;
    private final String broadcastUserId;
    private final String broadcastUserPassword;

    private AppConfig(Path home, Properties p) {
        this.home = home;
        this.port = intProp(p, "Port", 25555, 1, 65535);
        this.useTestTelemetry = Boolean.parseBoolean(p.getProperty("UseTestTelemetry", "false").trim());
        this.keysLanOnly = Boolean.parseBoolean(p.getProperty("KeysLanOnly", "true").trim());
        this.keysAnyWindow = Boolean.parseBoolean(p.getProperty("KeysAnyWindow", "false").trim());
        this.keyPressMs = intProp(p, "KeyPressMs", 80, 10, 2000);
        this.keyReleaseMs = intProp(p, "KeyReleaseMs", 40, 0, 2000);
        this.broadcastUrl = p.getProperty("BroadcastUrl", "").trim();
        this.broadcastRateSeconds = intProp(p, "BroadcastRate", 10, 1, 86400);
        this.broadcastUserId = p.getProperty("BroadcastUserId", "");
        this.broadcastUserPassword = p.getProperty("BroadcastUserPassword", "");
    }

    /** Carrega a configuracao a partir da pasta do programa. */
    public static AppConfig load(Path home) throws IOException {
        Properties p = new Properties();
        Path file = home.resolve("config").resolve("app.properties");
        if (Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                p.load(r);
            }
        }
        return new AppConfig(home, p);
    }

    /** Configuracao a partir de propriedades em memoria (testes). */
    public static AppConfig of(Path home, Properties p) {
        return new AppConfig(home, p);
    }

    /**
     * Pasta do programa: -Dets2painelweb.home, ou a pasta do .exe (jpackage), ou a pasta atual.
     */
    public static Path detectHome() {
        String h = System.getProperty("ets2painelweb.home");
        if (h != null && !h.isBlank()) return Paths.get(h).toAbsolutePath();
        String exe = System.getProperty("jpackage.app-path");
        if (exe != null && !exe.isBlank()) return Paths.get(exe).toAbsolutePath().getParent();
        return Paths.get("").toAbsolutePath();
    }

    public static String version() {
        String v = AppConfig.class.getPackage().getImplementationVersion();
        if (v != null) return v;
        try (InputStream in = AppConfig.class.getResourceAsStream("/version.txt")) {
            if (in != null) return new String(in.readAllBytes(), StandardCharsets.UTF_8).trim();
        } catch (IOException ignored) {
        }
        return "dev";
    }

    private static int intProp(Properties p, String key, int def, int min, int max) {
        try {
            int v = Integer.parseInt(p.getProperty(key, String.valueOf(def)).trim());
            return Math.max(min, Math.min(max, v));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public Path home() { return home; }
    public Path htmlDir() { return home.resolve("html"); }
    public Path configDir() { return home.resolve("config"); }
    public Path keysFile() { return configDir().resolve("keys.json"); }
    public Path pluginDll() { return home.resolve("plugins").resolve("ets2-telemetry-server.dll"); }
    public Path testTelemetryFile() { return home.resolve("Ets2TestTelemetry.json"); }
    public Path settingsFile() { return configDir().resolve("settings.json"); }

    public int port() { return port; }
    public boolean useTestTelemetry() { return useTestTelemetry; }
    public boolean keysLanOnly() { return keysLanOnly; }
    public boolean keysAnyWindow() { return keysAnyWindow; }
    public int keyPressMs() { return keyPressMs; }
    public int keyReleaseMs() { return keyReleaseMs; }
    public String broadcastUrl() { return broadcastUrl; }
    public int broadcastRateSeconds() { return broadcastRateSeconds; }
    public String broadcastUserId() { return broadcastUserId; }
    public String broadcastUserPassword() { return broadcastUserPassword; }
}
