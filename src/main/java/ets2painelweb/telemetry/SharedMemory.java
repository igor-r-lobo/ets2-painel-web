package ets2painelweb.telemetry;

import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.WinNT;
import ets2painelweb.win.Win32;

/**
 * Le a memoria compartilhada criada pelo plugin do jogo (port de SharedProcessMemory.cs).
 * Abre o mapeamento sob demanda; se o jogo ainda nao estiver aberto, tenta de novo
 * na proxima leitura.
 */
public final class SharedMemory implements AutoCloseable {

    public static final String MAP_NAME = "Local\\SimTelemetrySCS";

    private final String mapName;
    private final int size;
    private WinNT.HANDLE handle;
    private Pointer view;

    public SharedMemory(String mapName, int size) {
        this.mapName = mapName;
        this.size = size;
    }

    private void open() {
        if (view != null || !Win32.isWindows()) return;
        WinNT.HANDLE h = Win32.Kernel32Ex.INSTANCE.OpenFileMapping(Win32.FILE_MAP_READ, false, mapName);
        if (h == null) return;
        Pointer p = Win32.Kernel32Ex.INSTANCE.MapViewOfFile(h, Win32.FILE_MAP_READ, 0, 0, size);
        if (p == null) {
            Kernel32.INSTANCE.CloseHandle(h);
            return;
        }
        handle = h;
        view = p;
    }

    public synchronized boolean isConnected() {
        open();
        return view != null;
    }

    /** Copia a struct inteira; devolve null se o mapeamento nao existir. */
    public synchronized byte[] read() {
        open();
        if (view == null) return null;
        return view.getByteArray(0, size);
    }

    /** Solta o mapeamento (ex.: o jogo fechou), para reabrir quando ele voltar. */
    @Override
    public synchronized void close() {
        if (view != null) {
            Win32.Kernel32Ex.INSTANCE.UnmapViewOfFile(view);
            view = null;
        }
        if (handle != null) {
            Kernel32.INSTANCE.CloseHandle(handle);
            handle = null;
        }
    }
}
