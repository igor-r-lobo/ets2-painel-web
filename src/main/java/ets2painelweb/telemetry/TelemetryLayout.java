package ets2painelweb.telemetry;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Mapa de offsets da memoria compartilhada "Local\SimTelemetrySCS".
 *
 * O arquivo telemetry-layout.json e gerado por tools/layout-gen a partir da
 * struct C# original (Ets2TelemetryStructure.cs) usando Marshal.OffsetOf, de
 * modo que a leitura em Java fica byte a byte igual a do servidor C#.
 */
public final class TelemetryLayout {

    public enum Type {
        U8(1), I32(4), U32(4), I64(8), U64(8), F32(4), F64(8);
        public final int size;
        Type(int size) { this.size = size; }
    }

    public record Field(String name, int offset, Type type, int count) {
        public int byteSize() { return type.size * count; }
    }

    private static volatile TelemetryLayout instance;

    private final int size;
    private final Map<String, Field> fields;

    private TelemetryLayout(int size, Map<String, Field> fields) {
        this.size = size;
        this.fields = Collections.unmodifiableMap(fields);
    }

    public static TelemetryLayout get() {
        TelemetryLayout l = instance;
        if (l == null) {
            synchronized (TelemetryLayout.class) {
                l = instance;
                if (l == null) instance = l = loadResource("/telemetry-layout.json");
            }
        }
        return l;
    }

    static TelemetryLayout loadResource(String resource) {
        try (InputStream in = TelemetryLayout.class.getResourceAsStream(resource)) {
            if (in == null) throw new IllegalStateException("recurso nao encontrado: " + resource);
            JsonNode root = new ObjectMapper().readTree(in);
            Map<String, Field> map = new LinkedHashMap<>();
            for (JsonNode f : root.get("fields")) {
                Field field = new Field(
                        f.get("name").asText(),
                        f.get("offset").asInt(),
                        Type.valueOf(f.get("type").asText().toUpperCase()),
                        f.get("count").asInt());
                map.put(field.name(), field);
            }
            return new TelemetryLayout(root.get("size").asInt(), map);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Tamanho total da struct em bytes. */
    public int size() { return size; }

    public Map<String, Field> fields() { return fields; }

    public Field field(String name) {
        Field f = fields.get(name);
        if (f == null) throw new IllegalArgumentException("campo desconhecido na telemetria: " + name);
        return f;
    }
}
