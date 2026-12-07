package ets2painelweb.setup;

import com.sun.jna.platform.win32.Advapi32Util;
import com.sun.jna.platform.win32.WinReg;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Encontra a pasta de instalacao do jogo na Steam: pasta padrao da Steam (registro)
 * e todas as bibliotecas listadas em steamapps/libraryfolders.vdf.
 */
public final class SteamLocator {

    private static final Pattern VDF_PATH = Pattern.compile("\"path\"\\s+\"([^\"]+)\"");

    private SteamLocator() {}

    public static Optional<Path> steamPath() {
        try {
            String p = Advapi32Util.registryGetStringValue(WinReg.HKEY_CURRENT_USER, "Software\\Valve\\Steam", "SteamPath");
            if (p != null && !p.isBlank()) return Optional.of(Paths.get(p.replace('/', '\\')));
        } catch (RuntimeException | Error ignored) {
        }
        return Optional.empty();
    }

    /** Pastas de biblioteca da Steam (a principal primeiro). */
    public static List<Path> libraries() {
        Set<Path> libs = new LinkedHashSet<>();
        steamPath().ifPresent(steam -> {
            libs.add(steam);
            Path vdf = steam.resolve("steamapps").resolve("libraryfolders.vdf");
            libs.addAll(parseLibraryFolders(vdf));
        });
        return new ArrayList<>(libs);
    }

    static List<Path> parseLibraryFolders(Path vdf) {
        List<Path> out = new ArrayList<>();
        if (!Files.isRegularFile(vdf)) return out;
        try {
            Matcher m = VDF_PATH.matcher(Files.readString(vdf, StandardCharsets.UTF_8));
            while (m.find()) out.add(Paths.get(m.group(1).replace("\\\\", "\\")));
        } catch (IOException ignored) {
        }
        return out;
    }

    /** Procura steamapps/common/&lt;pasta do jogo&gt; em todas as bibliotecas. */
    public static Optional<Path> findGame(String gameDirName) {
        for (Path lib : libraries()) {
            Path p = lib.resolve("steamapps").resolve("common").resolve(gameDirName);
            if (PluginInstaller.isGamePathValid(p)) return Optional.of(p);
        }
        return Optional.empty();
    }
}
