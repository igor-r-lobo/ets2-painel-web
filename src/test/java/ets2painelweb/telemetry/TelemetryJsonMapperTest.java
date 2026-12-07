package ets2painelweb.telemetry;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class TelemetryJsonMapperTest {

    private final TelemetryStructLayout layout = TelemetryStructLayout.get();
    private final byte[] data = new byte[layout.totalBytes()];
    private final ByteBuffer buf = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);

    private void i32(String n, int v) { buf.putInt(layout.field(n).offset(), v); }
    private void f32(String n, float v) { buf.putFloat(layout.field(n).offset(), v); }
    private void f64(String n, double v) { buf.putDouble(layout.field(n).offset(), v); }
    private void u8(String n, int v) { buf.put(layout.field(n).offset(), (byte) v); }
    private void u64(String n, long v) { buf.putLong(layout.field(n).offset(), v); }
    private void str(String n, String v) {
        byte[] b = v.getBytes(StandardCharsets.UTF_8);
        buf.put(layout.field(n).offset(), b);
    }

    private JsonNode map(boolean running) {
        return TelemetryJsonMapper.toJson(new TelemetrySnapshot(layout, data), new TelemetryJsonMapper.GameProcessState(running, "ETS2"));
    }

    @Test
    void datasNoFormatoDaApi() {
        assertEquals("0001-01-01T00:00:00Z", TelemetryJsonMapper.secondsSinceYearOneToIsoDate(-5));
        assertEquals("0001-01-01T03:01:40Z", TelemetryJsonMapper.secondsSinceYearOneToIsoDate(10900));
        assertEquals("0001-01-09T18:09:00Z", TelemetryJsonMapper.minutesSinceYearOneToIsoDate(12609));
        assertEquals("0001-02-15T00:00:00Z", TelemetryJsonMapper.minutesSinceYearOneToIsoDate(45L * 1440));
    }

    @Test
    void jogoConectadoSoComPluginTempoEProcesso() {
        assertFalse(map(true).at("/game/connected").asBoolean());
        i32("ets2_telemetry_plugin_revision", 10);
        i32("timeAbsolute", 12609);
        assertTrue(map(true).at("/game/connected").asBoolean());
        assertFalse(map(false).at("/game/connected").asBoolean());
        JsonNode g = map(true).get("game");
        assertEquals("0001-01-09T18:09:00Z", g.get("time").asText());
        assertEquals("ETS2", g.get("gameName").asText());
        assertEquals("10", g.get("telemetryPluginVersion").asText());
    }

    @Test
    void caminhao() {
        f32("speed", 25f);
        f32("cruiseControlSpeed", 20f);
        u8("cruiseControl", 1);
        str("truckMake", "Volvo");
        str("shifterType", "automatic");
        i32("displayedGear", 7);
        u8("parkBrake", 1);
        u8("wipers", 1);
        f32("lightsDashboard", 0.5f);
        i32("retarderBrake", 2);
        f64("coordinateX", 123.5);
        JsonNode t = map(true).get("truck");
        assertEquals(90.0, t.get("speed").asDouble(), 1e-3);
        assertEquals(72.0, t.get("cruiseControlSpeed").asDouble(), 1e-3);
        assertTrue(t.get("cruiseControlOn").asBoolean());
        assertEquals("Volvo", t.get("make").asText());
        assertEquals("automatic", t.get("shifterType").asText());
        assertEquals(7, t.get("displayedGear").asInt());
        assertTrue(t.get("parkBrakeOn").asBoolean());
        assertTrue(t.get("wipersOn").asBoolean());
        assertTrue(t.get("lightsDashboardOn").asBoolean());
        assertEquals(2, t.get("retarderBrake").asInt());
        assertEquals(123.5, t.at("/placement/x").asDouble(), 1e-9);
        assertFalse(t.get("engineOn").asBoolean());
    }

    @Test
    void navegacaoEJob() {
        f32("navigationSpeedLimit", 25f);
        f32("navigationDistance", 132500.7f);
        f32("navigationTime", 10900f);
        u64("jobIncome", 2316);
        i32("timeAbsolute", 100);
        i32("jobDeadline", 160);
        str("jobCitySource", "Linz");
        JsonNode r = map(true);
        assertEquals(90, r.at("/navigation/speedLimit").asInt());
        assertEquals(132500, r.at("/navigation/estimatedDistance").asInt());
        assertEquals("0001-01-01T03:01:40Z", r.at("/navigation/estimatedTime").asText());
        assertEquals(2316, r.at("/job/income").asInt());
        assertEquals("0001-01-01T01:00:00Z", r.at("/job/remainingTime").asText());
        assertEquals("Linz", r.at("/job/sourceCity").asText());
    }

    @Test
    void carretas() {
        str("trailer0id", "derrick");
        str("trailer1id", "box");
        u8("trailer1attached", 1);
        JsonNode r = map(true);
        assertTrue(r.at("/trailer1/present").asBoolean());
        assertEquals("derrick", r.at("/trailer1/id").asText());
        assertEquals(1, r.at("/trailer1/trailerNumber").asInt());
        assertFalse(r.at("/trailer2/attached").asBoolean());
        u8("trailer0attached", 1);
        r = map(true);
        assertTrue(r.at("/trailer1/attached").asBoolean());
        assertTrue(r.at("/trailer2/attached").asBoolean());
        assertFalse(r.at("/trailer10/present").asBoolean());
    }

    @Test
    void textoSemTerminadorNaoQuebra() {
        TelemetryStructLayout.Field f = layout.field("shifterType");
        for (int i = 0; i < f.count(); i++) buf.put(f.offset() + i, (byte) 'a');
        assertEquals(f.count(), map(true).at("/truck/shifterType").asText().length());
    }
}
