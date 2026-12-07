package ets2painelweb.telemetry;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

/**
 * Copia (snapshot) da memoria compartilhada, com leitura por nome de campo.
 * Valores little-endian, como gravados pelo plugin.
 */
public final class RawTelemetry {

    private final TelemetryLayout layout;
    private final ByteBuffer buf;

    public RawTelemetry(TelemetryLayout layout, byte[] data) {
        if (data.length < layout.size())
            throw new IllegalArgumentException("buffer menor que a struct: " + data.length + " < " + layout.size());
        this.layout = layout;
        this.buf = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
    }

    /** Snapshot vazio (tudo zero): jogo nao conectado. */
    public static RawTelemetry empty(TelemetryLayout layout) {
        return new RawTelemetry(layout, new byte[layout.size()]);
    }

    private int off(String name, int index, TelemetryLayout.Type expected) {
        TelemetryLayout.Field f = layout.field(name);
        if (f.type() != expected)
            throw new IllegalArgumentException(name + " e " + f.type() + ", nao " + expected);
        if (index < 0 || index >= f.count())
            throw new IndexOutOfBoundsException(name + "[" + index + "]");
        return f.offset() + index * f.type().size;
    }

    public int u8(String name) { return buf.get(off(name, 0, TelemetryLayout.Type.U8)) & 0xFF; }
    public boolean bool(String name) { return u8(name) != 0; }
    public int i32(String name) { return buf.getInt(off(name, 0, TelemetryLayout.Type.I32)); }
    public long u32(String name) { return buf.getInt(off(name, 0, TelemetryLayout.Type.U32)) & 0xFFFFFFFFL; }
    public long i64(String name) { return buf.getLong(off(name, 0, TelemetryLayout.Type.I64)); }
    public long u64(String name) { return buf.getLong(off(name, 0, TelemetryLayout.Type.U64)); }
    public float f32(String name) { return buf.getFloat(off(name, 0, TelemetryLayout.Type.F32)); }
    public double f64(String name) { return buf.getDouble(off(name, 0, TelemetryLayout.Type.F64)); }

    public float f32(String name, int index) { return buf.getFloat(off(name, index, TelemetryLayout.Type.F32)); }
    public int u8(String name, int index) { return buf.get(off(name, index, TelemetryLayout.Type.U8)) & 0xFF; }

    /** Texto UTF-8 terminado em zero (sem terminador, usa o campo inteiro). */
    public String str(String name) {
        TelemetryLayout.Field f = layout.field(name);
        if (f.type() != TelemetryLayout.Type.U8)
            throw new IllegalArgumentException(name + " nao e texto");
        int start = f.offset();
        int len = 0;
        while (len < f.count() && buf.get(start + len) != 0) len++;
        byte[] b = new byte[len];
        buf.get(start, b, 0, len);
        return new String(b, StandardCharsets.UTF_8);
    }
}
