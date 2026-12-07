package ets2painelweb.setup;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Executa comandos do Windows, com ou sem elevacao (UAC). */
public final class Elevated {

    private static final Logger LOG = LoggerFactory.getLogger(Elevated.class);

    public record Result(int exitCode, String output) {}

    private Elevated() {}

    /** Executa sem elevacao e captura a saida. */
    public static Result run(List<String> command) throws IOException {
        Process p = new ProcessBuilder(command).redirectErrorStream(true).start();
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        try {
            if (!p.waitFor(60, TimeUnit.SECONDS)) {
                p.destroyForcibly();
                throw new IOException("tempo esgotado: " + command);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException(e);
        }
        return new Result(p.exitValue(), out);
    }

    /**
     * Executa o programa como administrador (o Windows mostra a janela do UAC)
     * e espera terminar. Devolve o codigo de saida do programa, ou -1 se o
     * usuario recusou a elevacao.
     */
    public static int runAsAdmin(String exe, List<String> args) throws IOException {
        List<String> quoted = new ArrayList<>();
        for (String a : args) quoted.add(psQuote(a));
        String script = "try { $p = Start-Process -FilePath " + psQuote(exe)
                + (quoted.isEmpty() ? "" : " -ArgumentList " + String.join(",", quoted))
                + " -Verb RunAs -WindowStyle Hidden -Wait -PassThru; exit $p.ExitCode } catch { exit -1 }";
        LOG.info("Executando como administrador: {} {}", exe, args);
        Result r = run(List.of("powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass",
                "-Command", script));
        return r.exitCode();
    }

    /** Texto entre aspas simples do PowerShell (aspas simples internas sao dobradas). */
    static String psQuote(String s) {
        return "'" + s.replace("'", "''") + "'";
    }
}
