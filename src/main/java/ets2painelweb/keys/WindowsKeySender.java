package ets2painelweb.keys;

import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef;
import com.sun.jna.platform.win32.WinUser;
import com.sun.jna.ptr.IntByReference;
import ets2painelweb.telemetry.GameProcess;

/**
 * Envia teclas por scancode com SendInput (o jogo le scancodes, nao codigos
 * virtuais). Port de ApertarTecla/Enviar/JogoEmFoco do Fh6Teclas.cs.
 */
public final class WindowsKeySender implements KeySender {

    private static final int KEYEVENTF_KEYUP = 0x0002;
    private static final int KEYEVENTF_SCANCODE = 0x0008;

    private final Object lock = new Object();

    @Override
    public void press(int scancode, int pressMs, int releaseMs) {
        synchronized (lock) {
            send(scancode, KEYEVENTF_SCANCODE);
            sleep(pressMs); // o jogo precisa "ver" a tecla pressionada por alguns quadros
            send(scancode, KEYEVENTF_SCANCODE | KEYEVENTF_KEYUP);
            sleep(releaseMs);
        }
    }

    private static void send(int scancode, int flags) {
        WinUser.INPUT input = new WinUser.INPUT();
        input.type = new WinDef.DWORD(WinUser.INPUT.INPUT_KEYBOARD);
        input.input.setType("ki");
        input.input.ki.wVk = new WinDef.WORD(0);
        input.input.ki.wScan = new WinDef.WORD(scancode);
        input.input.ki.dwFlags = new WinDef.DWORD(flags);
        input.input.ki.time = new WinDef.DWORD(0);
        input.input.ki.dwExtraInfo = new com.sun.jna.platform.win32.BaseTSD.ULONG_PTR(0);
        WinUser.INPUT[] arr = (WinUser.INPUT[]) input.toArray(1);
        User32.INSTANCE.SendInput(new WinDef.DWORD(1), arr, input.size());
    }

    @Override
    public String foregroundProcess() {
        try {
            WinDef.HWND hwnd = User32.INSTANCE.GetForegroundWindow();
            if (hwnd == null) return null;
            IntByReference pid = new IntByReference();
            User32.INSTANCE.GetWindowThreadProcessId(hwnd, pid);
            return ProcessHandle.of(pid.getValue()).map(GameProcess::processName).orElse(null);
        } catch (RuntimeException | Error e) {
            return null;
        }
    }

    private static void sleep(int ms) {
        if (ms <= 0) return;
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
