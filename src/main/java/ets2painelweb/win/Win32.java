package ets2painelweb.win;

import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.WinNT;
import com.sun.jna.win32.StdCallLibrary;
import com.sun.jna.win32.W32APIOptions;

/** Funcoes Win32 que nao existem prontas no jna-platform. */
public final class Win32 {

    private Win32() {}

    public static final int FILE_MAP_READ = 0x0004;

    public interface Kernel32Ex extends StdCallLibrary {
        Kernel32Ex INSTANCE = Native.load("kernel32", Kernel32Ex.class, W32APIOptions.UNICODE_OPTIONS);

        WinNT.HANDLE OpenFileMapping(int dwDesiredAccess, boolean bInheritHandle, String lpName);

        Pointer MapViewOfFile(WinNT.HANDLE hFileMappingObject, int dwDesiredAccess,
                              int dwFileOffsetHigh, int dwFileOffsetLow, long dwNumberOfBytesToMap);

        boolean UnmapViewOfFile(Pointer lpBaseAddress);
    }

    public static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }
}
