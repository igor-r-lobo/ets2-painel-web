package ets2painelweb.setup;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;

public final class LocalSubnetFirewallRule {

    private static final Logger LOG = LoggerFactory.getLogger(LocalSubnetFirewallRule.class);

    private final int port;

    public LocalSubnetFirewallRule(int port) {
        this.port = port;
    }

    public String ruleName() {
        return "ETS2 PAINEL WEB (PORT " + port + ")";
    }

    public boolean exists() {
        try {
            WindowsCommandRunner.CommandResult result = WindowsCommandRunner.runAndCaptureOutput(
                    List.of("netsh", "advfirewall", "firewall", "show", "rule", "name=" + ruleName()));
            return result.exitCode() == 0 && result.output().contains(String.valueOf(port));
        } catch (IOException e) {
            LOG.warn("Nao foi possivel consultar o firewall: {}", e.getMessage());
            return false;
        }
    }

    public void createAsAdministrator() throws IOException {
        LOG.info("Criando regra de firewall '{}'", ruleName());
        int exitCode = WindowsCommandRunner.runAsAdministratorWithUacPromptAndWait("netsh.exe", List.of(
                "advfirewall", "firewall", "add", "rule",
                "name=\"" + ruleName() + "\"", "dir=in", "action=allow", "protocol=TCP",
                "localport=" + port, "remoteip=localsubnet"));
        if (exitCode != 0)
            throw new IOException("Nao foi possivel configurar o Firewall do Windows (codigo " + exitCode + ").\n"
                    + "Se usa outro firewall, libere a porta TCP " + port + " manualmente.");
    }

    public void deleteAsAdministrator() throws IOException {
        LOG.info("Apagando regra de firewall '{}'", ruleName());
        int exitCode = WindowsCommandRunner.runAsAdministratorWithUacPromptAndWait("netsh.exe", List.of(
                "advfirewall", "firewall", "delete", "rule", "name=\"" + ruleName() + "\""));
        if (exitCode != 0)
            throw new IOException("Nao foi possivel apagar a regra do firewall (codigo " + exitCode + ").");
    }
}
