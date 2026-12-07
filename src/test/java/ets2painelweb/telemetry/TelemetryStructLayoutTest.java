package ets2painelweb.telemetry;

import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TelemetryStructLayoutTest {

    private final TelemetryStructLayout layout = TelemetryStructLayout.get();

    @Test
    void tamanhoIgualAoDaStructCSharp() {
        assertEquals(21520, layout.totalBytes());
    }

    @Test
    void offsetsConhecidos() {
        assertEquals(0, layout.field("time").offset());
        assertEquals(948, layout.field("speed").offset());
        assertEquals(2364, layout.field("truckMake").offset());
        assertEquals(4000, layout.field("jobIncome").offset());
        assertEquals(6080, layout.field("trailer0attached").offset());
        assertEquals(21456, layout.field("trailer9licensePlateCountryId").offset());
    }

    @Test
    void camposNaoSeSobrepoemECabemNaStruct() {
        List<TelemetryStructLayout.Field> fields = layout.fields().values().stream()
                .sorted(Comparator.comparingInt(TelemetryStructLayout.Field::offset)).toList();
        int end = 0;
        for (TelemetryStructLayout.Field f : fields) {
            assertTrue(f.offset() >= end, "sobreposicao em " + f.name());
            end = f.offset() + f.byteSize();
        }
        assertTrue(end <= layout.totalBytes());
    }

    @Test
    void campoDesconhecidoDaErro() {
        assertThrows(IllegalArgumentException.class, () -> layout.field("naoExiste"));
    }
}
