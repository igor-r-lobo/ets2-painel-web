package ets2painelweb.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class PersistedSettings {

    private static final Logger LOG = LoggerFactory.getLogger(PersistedSettings.class);
    private static final ObjectMapper JSON = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    public String ets2GamePath;
    public String atsGamePath;
    public String defaultNetworkInterface;
    public boolean firewallSetupHadErrors;

    private transient Path file;

    public static PersistedSettings load(Path file) {
        PersistedSettings settings = null;
        if (Files.exists(file)) {
            try {
                settings = JSON.readValue(file.toFile(), PersistedSettings.class);
            } catch (IOException e) {
                LOG.warn("settings.json invalido, usando padroes: {}", e.getMessage());
            }
        }
        if (settings == null) settings = new PersistedSettings();
        settings.file = file;
        return settings;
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
