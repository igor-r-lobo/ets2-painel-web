package ets2painelweb.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Preferencias gravadas pelo programa (config/settings.json): pastas dos jogos,
 * interface de rede escolhida etc. Equivale ao Settings.cs original.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public final class Settings {

    private static final Logger LOG = LoggerFactory.getLogger(Settings.class);
    private static final ObjectMapper JSON = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    public String ets2GamePath;
    public String atsGamePath;
    public String defaultNetworkInterface;
    public boolean firewallSetupHadErrors;

    private transient Path file;

    public static Settings load(Path file) {
        Settings s = null;
        if (Files.exists(file)) {
            try {
                s = JSON.readValue(file.toFile(), Settings.class);
            } catch (IOException e) {
                LOG.warn("settings.json invalido, usando padroes: {}", e.getMessage());
            }
        }
        if (s == null) s = new Settings();
        s.file = file;
        return s;
    }

    public synchronized void save() {
        if (file == null) return;
        try {
            Files.createDirectories(file.getParent());
            JSON.writeValue(file.toFile(), this);
        } catch (IOException e) {
            LOG.error("Nao foi possivel gravar {}", file, e);
        }
    }
}
