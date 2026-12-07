package ets2painelweb.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import ets2painelweb.config.AppConfig;
import ets2painelweb.keys.KeyService;
import ets2painelweb.telemetry.TelemetryService;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Servidor HTTP/WebSocket unico (porta 25555):
 *
 *   GET  /                      index.html (com %SERVER_VERSION%)
 *   GET  /config.json           lista de skins
 *   GET  /**                    arquivos de html/
 *   GET|POST /api/ets2/telemetry  JSON da telemetria
 *   WS   /api/ws                cliente envia "r", servidor responde o JSON
 *   GET  /api/keys/ping         {"ok":true,"jogoEmFoco":...}
 *   GET  /api/keys/{acao}       aperta a tecla no PC
 */
public final class WebServer implements AutoCloseable {

    private static final Logger LOG = LoggerFactory.getLogger(WebServer.class);
    private static final ObjectMapper JSON = new ObjectMapper();

    public static final String TELEMETRY_PATH = "/api/ets2/telemetry";
    public static final String WS_PATH = "/api/ws";

    private static final Map<String, String> MIME = Map.ofEntries(
            Map.entry("html", "text/html; charset=utf-8"),
            Map.entry("htm", "text/html; charset=utf-8"),
            Map.entry("css", "text/css; charset=utf-8"),
            Map.entry("js", "application/javascript; charset=utf-8"),
            Map.entry("json", "application/json; charset=utf-8"),
            Map.entry("txt", "text/plain; charset=utf-8"),
            Map.entry("svg", "image/svg+xml"),
            Map.entry("png", "image/png"),
            Map.entry("jpg", "image/jpeg"),
            Map.entry("jpeg", "image/jpeg"),
            Map.entry("gif", "image/gif"),
            Map.entry("ico", "image/x-icon"),
            Map.entry("ttf", "font/ttf"),
            Map.entry("otf", "font/otf"),
            Map.entry("woff", "font/woff"),
            Map.entry("woff2", "font/woff2"),
            Map.entry("eot", "application/vnd.ms-fontobject"),
            Map.entry("webmanifest", "application/manifest+json"),
            Map.entry("map", "application/json"));

    private final Javalin app;
    private final Path htmlDir;
    private final TelemetryService telemetry;
    private final KeyService keys;
    private final String version;

    public WebServer(AppConfig config, TelemetryService telemetry, KeyService keys) {
        this(config.htmlDir(), telemetry, keys, AppConfig.version());
    }

    public WebServer(Path htmlDir, TelemetryService telemetry, KeyService keys, String version) {
        this.htmlDir = htmlDir.toAbsolutePath().normalize();
        this.telemetry = telemetry;
        this.keys = keys;
        this.version = version;
        this.app = Javalin.create(cfg -> {
            cfg.showJavalinBanner = false;
            cfg.http.defaultContentType = "application/json";
        });
        routes();
    }

    /** Para testes (javalin-testtools). */
    public Javalin javalin() {
        return app;
    }

    public void start(int port) {
        app.start(port);
        LOG.info("Servidor ouvindo na porta {}", port);
    }

    @Override
    public void close() {
        app.stop();
    }

    private void routes() {
        // CORS liberado como no original (o menu pode testar outro IP)
        app.before(ctx -> {
            ctx.header("Access-Control-Allow-Origin", "*");
            ctx.header("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
            ctx.header("Access-Control-Allow-Headers", "*");
        });
        app.options("/<path>", ctx -> ctx.status(HttpStatus.NO_CONTENT));

        // ---- telemetria ----
        app.get(TELEMETRY_PATH, this::telemetry);
        app.post(TELEMETRY_PATH, this::telemetry);
        app.ws(WS_PATH, ws -> {
            ws.onConnect(ctx -> ctx.session.setIdleTimeout(java.time.Duration.ofSeconds(30)));
            ws.onMessage(ctx -> ctx.send(telemetry.json()));
        });

        // ---- botoes ----
        app.get("/api/keys/ping", ctx -> {
            String ip = remoteIp(ctx);
            if (!keys.isAllowed(ip)) {
                error(ctx, KeyService.Result.FORBIDDEN);
                return;
            }
            ObjectNode r = JSON.createObjectNode();
            r.put("ok", true);
            r.put("jogoEmFoco", keys.anyWindow() || keys.isGameFocused());
            noCache(ctx);
            ctx.contentType("application/json").result(r.toString());
        });
        app.get("/api/keys/{action}", ctx -> {
            KeyService.Result res = keys.press(ctx.pathParam("action"), remoteIp(ctx));
            if (res == KeyService.Result.OK) {
                noCache(ctx);
                ctx.contentType("application/json").result("{\"ok\":true}");
            } else {
                error(ctx, res);
            }
        });
        app.get("/api/<path>", ctx -> {
            ctx.status(HttpStatus.NOT_FOUND).contentType("application/json")
                    .result("{\"ok\":false,\"erro\":\"rota invalida\"}");
        });

        // ---- app / skins ----
        app.get("/", this::index);
        app.get("/config.json", this::skinConfig);
        app.get("/<path>", this::staticFile);
    }

    private void telemetry(Context ctx) {
        noCache(ctx);
        ctx.contentType("application/json; charset=utf-8").result(telemetry.json());
    }

    private void index(Context ctx) throws IOException {
        Path index = htmlDir.resolve("index.html");
        if (!Files.isRegularFile(index)) {
            ctx.status(HttpStatus.NOT_FOUND).result("index.html nao encontrado em " + htmlDir);
            return;
        }
        String html = Files.readString(index, StandardCharsets.UTF_8).replace("%SERVER_VERSION%", version);
        noCache(ctx);
        ctx.contentType("text/html; charset=utf-8").result(html);
    }

    /** Equivale ao GetSkinConfig: junta o bloco "config" de cada skins/x/config.json. */
    private void skinConfig(Context ctx) throws IOException {
        ArrayNode skins = JSON.createArrayNode();
        Path dir = htmlDir.resolve("skins");
        if (Files.isDirectory(dir)) {
            List<Path> dirs = new ArrayList<>();
            try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir, Files::isDirectory)) {
                ds.forEach(dirs::add);
            }
            dirs.sort(null);
            for (Path d : dirs) {
                Path cfg = d.resolve("config.json");
                if (!Files.isRegularFile(cfg)) continue;
                try {
                    JsonNode node = JSON.readTree(cfg.toFile()).get("config");
                    if (node != null) skins.add(node);
                } catch (IOException e) {
                    LOG.error("config.json invalido: {}", cfg, e);
                }
            }
        }
        ObjectNode root = JSON.createObjectNode();
        root.set("skins", skins);
        noCache(ctx);
        ctx.contentType("application/json; charset=utf-8").result(root.toString());
    }

    private void staticFile(Context ctx) throws IOException {
        Path file = resolveSafe(ctx.path());
        if (file == null || !Files.isRegularFile(file)) {
            ctx.status(HttpStatus.NOT_FOUND).contentType("text/plain").result("Nao encontrado");
            return;
        }
        String name = file.getFileName().toString();
        int dot = name.lastIndexOf('.');
        String ext = dot >= 0 ? name.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
        ctx.contentType(MIME.getOrDefault(ext, "application/octet-stream"));
        // skins sao editadas com frequencia: sempre revalidar
        ctx.header("Cache-Control", "no-cache");
        InputStream in = Files.newInputStream(file);
        ctx.result(in);
    }

    /** Resolve o caminho pedido dentro de html/, recusando ".." e caminhos absolutos. */
    Path resolveSafe(String urlPath) {
        // decodifica %XX (ex.: espacos em nomes de fontes) sem transformar '+' em espaco
        String p = java.net.URLDecoder.decode(urlPath.replace("+", "%2B"), StandardCharsets.UTF_8);
        if (p.contains("\0")) return null;
        while (p.startsWith("/")) p = p.substring(1);
        if (p.isEmpty()) return null;
        Path target = htmlDir.resolve(p).normalize();
        return target.startsWith(htmlDir) ? target : null;
    }

    private static String remoteIp(Context ctx) {
        return ctx.req().getRemoteAddr();
    }

    private static void noCache(Context ctx) {
        ctx.header("Cache-Control", "no-store, no-cache");
    }

    private static void error(Context ctx, KeyService.Result r) {
        ObjectNode n = JSON.createObjectNode();
        n.put("ok", false);
        n.put("erro", r.message);
        noCache(ctx);
        ctx.status(r.httpStatus).contentType("application/json").result(n.toString());
    }
}
