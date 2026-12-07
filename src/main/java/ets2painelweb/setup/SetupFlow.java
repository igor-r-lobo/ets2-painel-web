package ets2painelweb.setup;

import ets2painelweb.config.AppConfig;
import ets2painelweb.config.Settings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.awt.Component;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;

/**
 * Primeira execucao / reinstalacao: instala o plugin no ETS2 e no ATS e cria a
 * regra de firewall (equivale ao SetupForm + SetupManager do original).
 */
public final class SetupFlow {

    private static final Logger LOG = LoggerFactory.getLogger(SetupFlow.class);

    private final AppConfig config;
    private final Settings settings;
    private final PluginInstaller plugins;
    private final FirewallSetup firewall;

    public SetupFlow(AppConfig config, Settings settings) {
        this.config = config;
        this.settings = settings;
        this.plugins = new PluginInstaller(config.pluginDll());
        this.firewall = new FirewallSetup(config.port());
    }

    public boolean isComplete() {
        return plugins.isPluginValid(settings.ets2GamePath)
                && plugins.isPluginValid(settings.atsGamePath)
                && (settings.firewallSetupHadErrors || firewall.isInstalled());
    }

    /** Instala o que estiver faltando, perguntando ao usuario quando preciso. */
    public void run(Component owner, boolean force) {
        settings.ets2GamePath = installGame(owner, PluginInstaller.Game.ETS2, settings.ets2GamePath, force);
        settings.atsGamePath = installGame(owner, PluginInstaller.Game.ATS, settings.atsGamePath, force);
        settings.save();

        if (!settings.firewallSetupHadErrors && !firewall.isInstalled()) {
            int r = JOptionPane.showConfirmDialog(owner,
                    "Para o celular/tablet acessar o painel, o Windows precisa liberar a porta "
                            + config.port() + " no Firewall (somente para a rede local).\n"
                            + "O Windows vai pedir permissao de administrador. Liberar agora?",
                    "Firewall", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (r == JOptionPane.YES_OPTION) {
                try {
                    firewall.install();
                } catch (IOException e) {
                    LOG.error("Firewall", e);
                    settings.firewallSetupHadErrors = true;
                    settings.save();
                    JOptionPane.showMessageDialog(owner, e.getMessage(), "Firewall", JOptionPane.WARNING_MESSAGE);
                }
            } else {
                settings.firewallSetupHadErrors = true; // nao perguntar de novo
                settings.save();
            }
        }
    }

    private String installGame(Component owner, PluginInstaller.Game game, String current, boolean force) {
        if (!force && plugins.isPluginValid(current)) return current;

        Path path = null;
        if (current != null && !PluginInstaller.isSkipped(current) && PluginInstaller.isGamePathValid(Paths.get(current)))
            path = Paths.get(current);
        if (path == null) path = SteamLocator.findGame(game.dirName).orElse(null);

        while (path == null || !PluginInstaller.isGamePathValid(path)) {
            int r = JOptionPane.showConfirmDialog(owner,
                    "Nao encontrei a pasta do " + game.dirName + ".\n"
                            + "Se voce nao tem este jogo, clique em Cancelar para pular.\n"
                            + "Senao, clique em OK e escolha a pasta, por exemplo:\n"
                            + "D:\\STEAM\\steamapps\\common\\" + game.dirName,
                    game.shortName, JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
            if (r != JOptionPane.OK_OPTION) return PluginInstaller.SKIPPED;
            Optional<Path> chosen = chooseFolder(owner, "Pasta do " + game.dirName);
            if (chosen.isEmpty()) return PluginInstaller.SKIPPED;
            path = chosen.get();
        }

        try {
            plugins.install(path);
            LOG.info("Plugin instalado no {} ({})", game.shortName, path);
        } catch (IOException e) {
            LOG.error("Falha ao instalar plugin no {}", game.shortName, e);
            JOptionPane.showMessageDialog(owner, "Nao foi possivel instalar o plugin no " + game.dirName + ":\n"
                    + e.getMessage(), "Plugin", JOptionPane.ERROR_MESSAGE);
        }
        return path.toString();
    }

    /** Remove plugin dos dois jogos e a regra de firewall. */
    public void uninstall(Component owner) {
        StringBuilder errors = new StringBuilder();
        for (String g : new String[]{settings.ets2GamePath, settings.atsGamePath}) {
            try {
                plugins.uninstall(g);
            } catch (IOException e) {
                errors.append(e.getMessage()).append('\n');
            }
        }
        if (firewall.isInstalled()) {
            try {
                firewall.uninstall();
            } catch (IOException e) {
                errors.append(e.getMessage()).append('\n');
            }
        }
        settings.ets2GamePath = null;
        settings.atsGamePath = null;
        settings.firewallSetupHadErrors = false;
        settings.save();
        if (errors.length() > 0)
            JOptionPane.showMessageDialog(owner, errors.toString(), "Desinstalar", JOptionPane.WARNING_MESSAGE);
        else
            JOptionPane.showMessageDialog(owner, "Plugin e regra de firewall removidos.", "Desinstalar",
                    JOptionPane.INFORMATION_MESSAGE);
    }

    private static Optional<Path> chooseFolder(Component owner, String title) {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle(title);
        fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        fc.setAcceptAllFileFilterUsed(false);
        return fc.showOpenDialog(owner) == JFileChooser.APPROVE_OPTION
                ? Optional.of(fc.getSelectedFile().toPath()) : Optional.empty();
    }
}
