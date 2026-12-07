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

public final class SteamLibraryLocator {

    private static final Pattern LIBRARY_PATH_IN_VDF = Pattern.compile("\"path\"\\s+\"([^\"]+)\"");

    private SteamLibraryLocator() {}

    public static Optional<Path> steamInstallFolderFromRegistry() {
        try {
            String path = Advapi32Util.registryGetStringValue(WinReg.HKEY_CURRENT_USER, "Software\\Valve\\Steam", "SteamPath");
            if (path != null && !path.isBlank()) return Optional.of(Paths.get(path.replace('/', '\\')));
        } catch (RuntimeException | Error ignored) {
        }
        return Optional.empty();
    }

    public static List<Path> libraryFoldersMainFirst() {
        Set<Path> libraries = new LinkedHashSet<>();
        steamInstallFolderFromRegistry().ifPresent(steam -> {
            libraries.add(steam);
            libraries.addAll(parseLibraryFolders(steam.resolve("steamapps").resolve("libraryfolders.vdf")));
        });
        return new ArrayList<>(libraries);
    }

    static List<Path> parseLibraryFolders(Path libraryFoldersVdf) {
        List<Path> libraries = new ArrayList<>();
        if (!Files.isRegularFile(libraryFoldersVdf)) return libraries;
        try {
            Matcher matcher = LIBRARY_PATH_IN_VDF.matcher(Files.readString(libraryFoldersVdf, StandardCharsets.UTF_8));
            while (matcher.find()) libraries.add(Paths.get(matcher.group(1).replace("\\\\", "\\")));
        } catch (IOException ignored) {
        }
        return libraries;
    }

    public static Optional<Path> findGameFolder(String steamFolderName) {
        for (Path library : libraryFoldersMainFirst()) {
            Path candidate = library.resolve("steamapps").resolve("common").resolve(steamFolderName);
            if (PluginInstaller.isGameFolder(candidate)) return Optional.of(candidate);
        }
        return Optional.empty();
    }
}
