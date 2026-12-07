package ets2painelweb.broadcast;

import ets2painelweb.config.AppConfig;
import ets2painelweb.telemetry.TelemetryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Envia a telemetria por POST para BroadcastUrl a cada BroadcastRate segundos,
 * com os cabecalhos X-UserId e X-UserPassword em Base64 (igual ao original).
 */
public final class Broadcaster implements AutoCloseable {

    private static final Logger LOG = LoggerFactory.getLogger(Broadcaster.class);

    private final AppConfig config;
    private final TelemetryService telemetry;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private ScheduledExecutorService timer;

    public Broadcaster(AppConfig config, TelemetryService telemetry) {
        this.config = config;
        this.telemetry = telemetry;
    }

    public boolean isEnabled() {
        return !config.broadcastUrl().isEmpty();
    }

    public void start() {
        if (!isEnabled()) return;
        timer = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "broadcast");
            t.setDaemon(true);
            return t;
        });
        timer.scheduleWithFixedDelay(this::send, config.broadcastRateSeconds(), config.broadcastRateSeconds(),
                TimeUnit.SECONDS);
        LOG.info("Broadcast ligado para {} a cada {} s", config.broadcastUrl(), config.broadcastRateSeconds());
    }

    private void send() {
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(config.broadcastUrl()))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json; charset=utf-8")
                    .header("X-UserId", b64(config.broadcastUserId()))
                    .header("X-UserPassword", b64(config.broadcastUserPassword()))
                    .POST(HttpRequest.BodyPublishers.ofString(telemetry.json(), StandardCharsets.UTF_8))
                    .build();
            http.send(req, HttpResponse.BodyHandlers.discarding());
        } catch (Exception e) {
            LOG.error("Falha no broadcast: {}", e.toString());
        }
    }

    private static String b64(String s) {
        return Base64.getEncoder().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public void close() {
        if (timer != null) timer.shutdownNow();
    }
}
