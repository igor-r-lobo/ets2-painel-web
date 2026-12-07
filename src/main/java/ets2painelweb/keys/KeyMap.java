package ets2painelweb.keys;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Lista branca acao -> scancode (config/keys.json). Somente estas acoes podem
 * ser disparadas pela skin. Sem o arquivo, usa os mesmos valores do FH6 Teclas.
 */
public final class KeyMap {

    public record Action(String name, int scancode, String key, String description) {}

    private final Map<String, Action> actions;

    private KeyMap(Map<String, Action> actions) {
        this.actions = Collections.unmodifiableMap(actions);
    }

    public static KeyMap defaults() {
        Map<String, Action> m = new LinkedHashMap<>();
        put(m, "parkbrake", 0x39, "Espaco", "freio de mao");
        put(m, "wiperup", 0x19, "P", "liga / aumenta limpador");
        put(m, "wiperdown", 0x2E, "C", "reduz / desliga limpador");
        put(m, "trailer", 0x14, "T", "acoplar / desacoplar carreta");
        put(m, "hazard", 0x21, "F", "pisca-alerta");
        put(m, "startstop", 0x10, "Q", "botao Start/Stop (toque)");
        put(m, "engine", 0x12, "E", "botao Start/Stop (segurar)");
        put(m, "ok", 0x1C, "Enter", "botao OK");
        return new KeyMap(m);
    }

    public static KeyMap load(Path file) throws IOException {
        if (!Files.exists(file)) return defaults();
        JsonNode root = new ObjectMapper().readTree(file.toFile());
        JsonNode acoes = root.path("acoes");
        Map<String, Action> m = new LinkedHashMap<>();
        var it = acoes.fields();
        while (it.hasNext()) {
            var e = it.next();
            String name = e.getKey().toLowerCase(Locale.ROOT);
            int scan = parseScancode(e.getValue().path("scancode").asText());
            put(m, name, scan, e.getValue().path("tecla").asText(""), e.getValue().path("descricao").asText(""));
        }
        if (m.isEmpty()) throw new IOException("keys.json sem acoes");
        return new KeyMap(m);
    }

    static int parseScancode(String s) throws IOException {
        String t = s.trim().toLowerCase(Locale.ROOT);
        try {
            int v = t.startsWith("0x") ? Integer.parseInt(t.substring(2), 16) : Integer.parseInt(t);
            if (v <= 0 || v > 0xFFFF) throw new NumberFormatException();
            return v;
        } catch (NumberFormatException e) {
            throw new IOException("scancode invalido em keys.json: " + s);
        }
    }

    private static void put(Map<String, Action> m, String name, int scan, String key, String desc) {
        m.put(name, new Action(name, scan, key, desc));
    }

    public Optional<Action> find(String name) {
        if (name == null) return Optional.empty();
        return Optional.ofNullable(actions.get(name.toLowerCase(Locale.ROOT)));
    }

    public Map<String, Action> all() {
        return actions;
    }
}
