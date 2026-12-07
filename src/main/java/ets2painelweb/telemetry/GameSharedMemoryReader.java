package ets2painelweb.telemetry;

import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.WinNT;
import ets2painelweb.win.Kernel32FileMapping;

public final class GameSharedMemoryReader implements AutoCloseable {

    public static final String MAP_NAME = "Local\\SimTelemetrySCS";

    private final String mapName;
    private final int size;
    private WinNT.HANDLE handle;
    private Pointer view;

    public GameSharedMemoryReader(String mapName, int size) {
        this.mapName = mapName;
        this.size = size;
    }

    private void openIfGameCreatedTheMapping() {
        if (view != null || !Kernel32FileMapping.isWindows()) return;
        WinNT.HANDLE mapping = Kernel32FileMapping.Functions.INSTANCE.OpenFileMapping(
                Kernel32FileMapping.FILE_MAP_READ, false, mapName);
        if (mapping == null) return;
        Pointer mappedView = Kernel32FileMapping.Functions.INSTANCE.MapViewOfFile(
                mapping, Kernel32FileMapping.FILE_MAP_READ, 0, 0, size);
        if (mappedView == null) {
            Kernel32.INSTANCE.CloseHandle(mapping);
            return;
        }
        handle = mapping;
        view = mappedView;
    }

    public synchronized boolean isConnected() {
        openIfGameCreatedTheMapping();
        return view != null;
    }

    public synchronized byte[] copyWholeStructOrNull() {
        openIfGameCreatedTheMapping();
        if (view == null) return null;
        return view.getByteArray(0, size);
    }

    @Override
    public synchronized void close() {
        if (view != null) {
            Kernel32FileMapping.Functions.INSTANCE.UnmapViewOfFile(view);
            view = null;
        }
        if (handle != null) {
            Kernel32.INSTANCE.CloseHandle(handle);
            handle = null;
        }
    }
}
