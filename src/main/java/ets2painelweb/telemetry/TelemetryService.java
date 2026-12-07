package ets2painelweb.telemetry;

import com.fasterxml.jackson.databind.ObjectMapper;
import ets2painelweb.config.AppConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Fonte unica do JSON de telemetria: o jogo (memoria compartilhada) ou o arquivo
 * Ets2TestTelemetry.json (UseTestTelemetry=true). Equivale a
 * Ets2TelemetryController.GetEts2TelemetryJson + Ets2TelemetryDataReader.
 */
public class TelemetryService implements AutoCloseable {

    private static final Logger LOG = LoggerFactory.getLogger(TelemetryService.class);
    private static final ObjectMapper JSON = new ObjectMapper();

    public enum Status { TEST_FILE, CONNECTED, GAME_RUNNING, GAME_NOT_RUNNING }

    private final AppConfig config;
    private final TelemetryLayout layout;
    private final SharedMemory memory;

    public TelemetryService(AppConfig config) {
        this.config = config;
        this.layout = TelemetryLayout.get();
        this.memory = new SharedMemory(SharedMemory.MAP_NAME, layout.size());
    }

    /** JSON atual da telemetria. */
    public synchronized String json() {
        if (config.useTestTelemetry()) {
            try {
                return Files.readString(config.testTelemetryFile(), StandardCharsets.UTF_8);
            } catch (IOException e) {
                LOG.error("Nao foi possivel ler {}", config.testTelemetryFile(), e);
            }
        }
        try {
            return JSON.writeValueAsString(TelemetryMapper.map(snapshot(), gameState()));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Copia da memoria do jogo (tudo zero se o jogo nao estiver aberto). */
    public synchronized RawTelemetry snapshot() {
        boolean running = GameProcess.isRunning();
        if (!running) {
            memory.close(); // reabre quando o jogo voltar (o mapeamento anterior fica com dados velhos)
            return RawTelemetry.empty(layout);
        }
        byte[] data = memory.read();
        return data == null ? RawTelemetry.empty(layout) : new RawTelemetry(layout, data);
    }

    protected TelemetryMapper.GameState gameState() {
        return new TelemetryMapper.GameState(GameProcess.isRunning(), GameProcess.lastRunningGameName());
    }

    public synchronized Status status() {
        if (config.useTestTelemetry()) return Status.TEST_FILE;
        if (!GameProcess.isRunning()) return Status.GAME_NOT_RUNNING;
        return memory.isConnected() ? Status.CONNECTED : Status.GAME_RUNNING;
    }

    @Override
    public synchronized void close() {
        memory.close();
    }
}
