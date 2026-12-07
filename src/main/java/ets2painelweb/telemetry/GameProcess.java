package ets2painelweb.telemetry;

import java.util.Locale;
import java.util.Optional;

/**
 * Verifica se o ETS2 ou o ATS esta rodando (port de Ets2ProcessHelper.cs).
 * A varredura de processos e feita no maximo uma vez por segundo.
 */
public final class GameProcess {

    public static final String ETS2_PROCESS = "eurotrucks2";
    public static final String ATS_PROCESS = "amtrucks";

    private static volatile long lastCheck;
    private static volatile boolean running;
    private static volatile String lastGameName;

    private GameProcess() {}

    /** "ETS2", "ATS" ou null se nenhum jogo foi visto ainda. */
    public static String lastRunningGameName() {
        return lastGameName;
    }

    public static boolean isRunning() {
        long now = System.currentTimeMillis();
        if (now - lastCheck > 1000) {
            lastCheck = now;
            Optional<String> game = ProcessHandle.allProcesses()
                    .map(GameProcess::gameOf)
                    .filter(g -> g != null)
                    .findFirst();
            running = game.isPresent();
            game.ifPresent(g -> lastGameName = g);
        }
        return running;
    }

    /** Nome do executavel sem pasta e sem ".exe", em minusculas. */
    public static String processName(ProcessHandle p) {
        Optional<String> cmd = p.info().command();
        if (cmd.isEmpty()) return null;
        String c = cmd.get();
        int slash = Math.max(c.lastIndexOf('\\'), c.lastIndexOf('/'));
        String n = c.substring(slash + 1).toLowerCase(Locale.ROOT);
        return n.endsWith(".exe") ? n.substring(0, n.length() - 4) : n;
    }

    private static String gameOf(ProcessHandle p) {
        String n = processName(p);
        if (ETS2_PROCESS.equals(n)) return "ETS2";
        if (ATS_PROCESS.equals(n)) return "ATS";
        return null;
    }
}
