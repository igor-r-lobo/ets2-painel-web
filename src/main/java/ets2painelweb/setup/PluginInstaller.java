package ets2painelweb.setup;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

/**
 * Instala o plugin de telemetria (ets2-telemetry-server.dll) em
 * &lt;jogo&gt;\bin\win_x64\plugins. Port de PluginSetup.cs.
 */
public final class PluginInstaller {

    private static final Logger LOG = LoggerFactory.getLogger(PluginInstaller.class);

    /** Valor gravado em settings.json quando o usuario nao tem o jogo. */
    public static final String SKIPPED = "N/A";
    public static final String DLL_NAME = "ets2-telemetry-server.dll";

    public enum Game {
        ETS2("ETS2", "Euro Truck Simulator 2"),
        ATS("ATS", "American Truck Simulator");

        public final String shortName;
        public final String dirName;

        Game(String shortName, String dirName) {
            this.shortName = shortName;
            this.dirName = dirName;
        }
    }

    private final Path localDll;

    public PluginInstaller(Path localDll) {
        this.localDll = localDll;
    }

    public static boolean isGamePathValid(Path gamePath) {
        return gamePath != null
                && Files.isRegularFile(gamePath.resolve("base.scs"))
                && Files.isDirectory(gamePath.resolve("bin"));
    }

    public static boolean isSkipped(String path) {
        return SKIPPED.equals(path);
    }

    public static Path pluginFile(Path gamePath) {
        return gamePath.resolve("bin").resolve("win_x64").resolve("plugins").resolve(DLL_NAME);
    }

    /** true se o caminho foi pulado ou se o plugin instalado e identico ao nosso. */
    public boolean isPluginValid(String gamePath) {
        if (isSkipped(gamePath)) return true;
        if (gamePath == null || gamePath.isBlank()) return false;
        Path g = Paths.get(gamePath);
        if (!isGamePathValid(g)) return false;
        Path installed = pluginFile(g);
        try {
            return Files.isRegularFile(installed) && md5(installed).equals(md5(localDll));
        } catch (IOException e) {
            return false;
        }
    }

    public void install(Path gamePath) throws IOException {
        Path target = pluginFile(gamePath);
        LOG.info("Copiando plugin para {}", target);
        try {
            Files.createDirectories(target.getParent());
            Files.copy(localDll, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (AccessDeniedException e) {
            // pasta protegida (ex.: Program Files): copia como administrador
            int code = Elevated.runAsAdmin("cmd.exe", List.of("/c",
                    "mkdir \"" + target.getParent() + "\" 2>nul & copy /y \"" + localDll + "\" \"" + target + "\""));
            if (code != 0 || !Files.isRegularFile(target))
                throw new IOException("Sem permissao para copiar o plugin para " + target, e);
        }
    }

    /** Renomeia o plugin para .bak (como o original). */
    public void uninstall(String gamePath) throws IOException {
        if (isSkipped(gamePath) || gamePath == null || gamePath.isBlank()) return;
        Path dll = pluginFile(Paths.get(gamePath));
        if (!Files.exists(dll)) return;
        Path bak = dll.resolveSibling(DLL_NAME.replace(".dll", ".bak"));
        LOG.info("Removendo plugin de {}", dll);
        try {
            Files.move(dll, bak, StandardCopyOption.REPLACE_EXISTING);
        } catch (AccessDeniedException e) {
            int code = Elevated.runAsAdmin("cmd.exe", List.of("/c", "move /y \"" + dll + "\" \"" + bak + "\""));
            if (code != 0) throw new IOException("Sem permissao para remover " + dll, e);
        }
    }

    static String md5(Path file) throws IOException {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            return HexFormat.of().formatHex(md.digest(Files.readAllBytes(file)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
