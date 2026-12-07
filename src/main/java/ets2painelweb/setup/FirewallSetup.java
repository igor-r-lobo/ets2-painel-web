package ets2painelweb.setup;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;

/**
 * Regra de entrada do Firewall do Windows para a porta do servidor, somente
 * para a sub-rede local (port de FirewallSetup.cs). Pede UAC apenas quando
 * precisa criar ou apagar a regra.
 */
public final class FirewallSetup {

    private static final Logger LOG = LoggerFactory.getLogger(FirewallSetup.class);

    private final int port;

    public FirewallSetup(int port) {
        this.port = port;
    }

    public String ruleName() {
        return "ETS2 PAINEL WEB (PORT " + port + ")";
    }

    public boolean isInstalled() {
        try {
            Elevated.Result r = Elevated.run(List.of("netsh", "advfirewall", "firewall", "show", "rule",
                    "name=" + ruleName()));
            return r.exitCode() == 0 && r.output().contains(String.valueOf(port));
        } catch (IOException e) {
            LOG.warn("Nao foi possivel consultar o firewall: {}", e.getMessage());
            return false;
        }
    }

    public void install() throws IOException {
        LOG.info("Criando regra de firewall '{}'", ruleName());
        int code = Elevated.runAsAdmin("netsh.exe", List.of("advfirewall", "firewall", "add", "rule",
                "name=\"" + ruleName() + "\"", "dir=in", "action=allow", "protocol=TCP",
                "localport=" + port, "remoteip=localsubnet"));
        if (code != 0) throw new IOException("Nao foi possivel configurar o Firewall do Windows (codigo " + code + ").\n"
                + "Se usa outro firewall, libere a porta TCP " + port + " manualmente.");
    }

    public void uninstall() throws IOException {
        LOG.info("Apagando regra de firewall '{}'", ruleName());
        int code = Elevated.runAsAdmin("netsh.exe", List.of("advfirewall", "firewall", "delete", "rule",
                "name=\"" + ruleName() + "\""));
        if (code != 0) throw new IOException("Nao foi possivel apagar a regra do firewall (codigo " + code + ").");
    }
}
