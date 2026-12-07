package ets2painelweb.telemetry;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public final class RunningGameDetector {

    public static final String ETS2_PROCESS = "eurotrucks2";
    public static final String ATS_PROCESS = "amtrucks";

    private static final long MIN_INTERVAL_BETWEEN_PROCESS_SCANS_MS = 1000;

    private static volatile long lastScanAtMs;
    private static volatile boolean gameRunningAtLastScan;
    private static volatile String lastSeenGameShortName;

    private RunningGameDetector() {}

    public static String lastSeenGameShortNameOrNull() {
        return lastSeenGameShortName;
    }

    public static boolean isGameRunning() {
        long now = System.currentTimeMillis();
        if (now - lastScanAtMs > MIN_INTERVAL_BETWEEN_PROCESS_SCANS_MS) {
            lastScanAtMs = now;
            Optional<String> game = ProcessHandle.allProcesses()
                    .map(RunningGameDetector::gameShortNameOrNull)
                    .filter(Objects::nonNull)
                    .findFirst();
            gameRunningAtLastScan = game.isPresent();
            game.ifPresent(name -> lastSeenGameShortName = name);
        }
        return gameRunningAtLastScan;
    }

    public static String executableNameLowercaseWithoutExe(ProcessHandle process) {
        Optional<String> command = process.info().command();
        if (command.isEmpty()) return null;
        String path = command.get();
        int lastSeparator = Math.max(path.lastIndexOf('\\'), path.lastIndexOf('/'));
        String name = path.substring(lastSeparator + 1).toLowerCase(Locale.ROOT);
        return name.endsWith(".exe") ? name.substring(0, name.length() - 4) : name;
    }

    private static String gameShortNameOrNull(ProcessHandle process) {
        String name = executableNameLowercaseWithoutExe(process);
        if (ETS2_PROCESS.equals(name)) return "ETS2";
        if (ATS_PROCESS.equals(name)) return "ATS";
        return null;
    }
}
