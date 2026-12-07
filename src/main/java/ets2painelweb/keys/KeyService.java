package ets2painelweb.keys;

import ets2painelweb.config.AppConfig;
import ets2painelweb.telemetry.GameProcess;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Regras dos botoes (iguais ao FH6 Teclas):
 *  - so aceita as acoes da lista branca (keys.json);
 *  - so aceita pedidos da rede local;
 *  - so aperta a tecla se o ETS2 ou o ATS estiver em primeiro plano.
 */
public final class KeyService {

    private static final Logger LOG = LoggerFactory.getLogger(KeyService.class);
    private static final Set<String> GAMES = Set.of(GameProcess.ETS2_PROCESS, GameProcess.ATS_PROCESS);
    private static final DateTimeFormatter HHMMSS = DateTimeFormatter.ofPattern("HH:mm:ss");

    public enum Result {
        OK(200, "ok"),
        FORBIDDEN(403, "fora da rede local"),
        UNKNOWN_ACTION(404, "acao desconhecida"),
        GAME_NOT_FOCUSED(409, "jogo nao esta em primeiro plano");

        public final int httpStatus;
        public final String message;

        Result(int httpStatus, String message) {
            this.httpStatus = httpStatus;
            this.message = message;
        }
    }

    private final KeyMap keyMap;
    private final KeySender sender;
    private final boolean lanOnly;
    private final boolean anyWindow;
    private final int pressMs;
    private final int releaseMs;
    private final List<Consumer<String>> listeners = new CopyOnWriteArrayList<>();

    public KeyService(KeyMap keyMap, KeySender sender, boolean lanOnly, boolean anyWindow, int pressMs, int releaseMs) {
        this.keyMap = keyMap;
        this.sender = sender;
        this.lanOnly = lanOnly;
        this.anyWindow = anyWindow;
        this.pressMs = pressMs;
        this.releaseMs = releaseMs;
    }

    public KeyService(KeyMap keyMap, KeySender sender, AppConfig c) {
        this(keyMap, sender, c.keysLanOnly(), c.keysAnyWindow(), c.keyPressMs(), c.keyReleaseMs());
    }

    /** Recebe cada linha de log das teclas (para a janela). */
    public void addListener(Consumer<String> l) {
        listeners.add(l);
    }

    public boolean isAllowed(String remoteIp) {
        return !lanOnly || LanGuard.isLocal(remoteIp);
    }

    public boolean isGameFocused() {
        String p = sender.foregroundProcess();
        return p != null && GAMES.contains(p);
    }

    public boolean anyWindow() {
        return anyWindow;
    }

    public KeyMap keyMap() {
        return keyMap;
    }

    public Result press(String action, String remoteIp) {
        if (!isAllowed(remoteIp)) {
            log(remoteIp, action, "RECUSADO (fora da rede local)");
            return Result.FORBIDDEN;
        }
        var a = keyMap.find(action);
        if (a.isEmpty()) return Result.UNKNOWN_ACTION;
        if (!anyWindow && !isGameFocused()) {
            log(remoteIp, a.get().name(), "IGNORADO (jogo nao esta em primeiro plano)");
            return Result.GAME_NOT_FOCUSED;
        }
        sender.press(a.get().scancode(), pressMs, releaseMs);
        log(remoteIp, a.get().name() + " [" + a.get().key() + "]", "ok");
        return Result.OK;
    }

    private void log(String ip, String action, String result) {
        String line = LocalTime.now().format(HHMMSS) + "  " + ip + "  " + action + "  " + result;
        LOG.info("tecla: {}", line);
        for (Consumer<String> l : listeners) {
            try {
                l.accept(line);
            } catch (RuntimeException ignored) {
            }
        }
    }
}
