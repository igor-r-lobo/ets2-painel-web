package ets2painelweb.setup;

import ets2painelweb.config.AppConfig;
import ets2painelweb.config.PersistedSettings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.awt.Component;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;

public final class FirstRunSetup {

    private static final Logger LOG = LoggerFactory.getLogger(FirstRunSetup.class);

    private final AppConfig config;
    private final PersistedSettings settings;
    private final PluginInstaller plugins;
    private final LocalSubnetFirewallRule firewall;

    public FirstRunSetup(AppConfig config, PersistedSettings settings) {
        this.config = config;
        this.settings = settings;
        this.plugins = new PluginInstaller(config.pluginDll());
        this.firewall = new LocalSubnetFirewallRule(config.port());
    }

    public boolean isComplete() {
        return plugins.isUpToDateOrGameNotOwned(settings.ets2GamePath)
                && plugins.isUpToDateOrGameNotOwned(settings.atsGamePath)
                && (settings.firewallSetupHadErrors || firewall.exists());
    }

    public void installMissing(Component owner, boolean reinstallPluginsEvenIfUpToDate) {
        settings.ets2GamePath = installPluginInGame(owner, PluginInstaller.Game.ETS2, settings.ets2GamePath,
                reinstallPluginsEvenIfUpToDate);
        settings.atsGamePath = installPluginInGame(owner, PluginInstaller.Game.ATS, settings.atsGamePath,
                reinstallPluginsEvenIfUpToDate);
        settings.save();

        if (!settings.firewallSetupHadErrors && !firewall.exists()) {
            int answer = JOptionPane.showConfirmDialog(owner,
                    "Para o celular/tablet acessar o painel, o Windows precisa liberar a porta "
                            + config.port() + " no Firewall (somente para a rede local).\n"
                            + "O Windows vai pedir permissao de administrador. Liberar agora?",
                    "Firewall", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (answer == JOptionPane.YES_OPTION) {
                try {
                    firewall.createAsAdministrator();
                } catch (IOException e) {
                    LOG.error("Firewall", e);
                    stopAskingAboutFirewall();
                    JOptionPane.showMessageDialog(owner, e.getMessage(), "Firewall", JOptionPane.WARNING_MESSAGE);
                }
            } else {
                stopAskingAboutFirewall();
            }
        }
    }

    private void stopAskingAboutFirewall() {
        settings.firewallSetupHadErrors = true;
        settings.save();
    }

    private String installPluginInGame(Component owner, PluginInstaller.Game game, String savedPath,
                                       boolean reinstallEvenIfUpToDate) {
        if (!reinstallEvenIfUpToDate && plugins.isUpToDateOrGameNotOwned(savedPath)) return savedPath;

        Path gameFolder = null;
        if (savedPath != null && !PluginInstaller.isMarkedAsNotOwned(savedPath)
                && PluginInstaller.isGameFolder(Paths.get(savedPath)))
            gameFolder = Paths.get(savedPath);
        if (gameFolder == null) gameFolder = SteamLibraryLocator.findGameFolder(game.steamFolderName).orElse(null);

        while (gameFolder == null || !PluginInstaller.isGameFolder(gameFolder)) {
            int answer = JOptionPane.showConfirmDialog(owner,
                    "Nao encontrei a pasta do " + game.steamFolderName + ".\n"
                            + "Se voce nao tem este jogo, clique em Cancelar para pular.\n"
                            + "Senao, clique em OK e escolha a pasta, por exemplo:\n"
                            + "D:\\STEAM\\steamapps\\common\\" + game.steamFolderName,
                    game.shortName, JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
            if (answer != JOptionPane.OK_OPTION) return PluginInstaller.GAME_NOT_OWNED_PATH_MARKER;
            Optional<Path> chosen = askUserForFolder(owner, "Pasta do " + game.steamFolderName);
            if (chosen.isEmpty()) return PluginInstaller.GAME_NOT_OWNED_PATH_MARKER;
            gameFolder = chosen.get();
        }

        try {
            plugins.install(gameFolder);
            LOG.info("Plugin instalado no {} ({})", game.shortName, gameFolder);
        } catch (IOException e) {
            LOG.error("Falha ao instalar plugin no {}", game.shortName, e);
            JOptionPane.showMessageDialog(owner, "Nao foi possivel instalar o plugin no " + game.steamFolderName
                    + ":\n" + e.getMessage(), "Plugin", JOptionPane.ERROR_MESSAGE);
        }
        return gameFolder.toString();
    }

    public void uninstallPluginsAndFirewallRule(Component owner) {
        StringBuilder errors = new StringBuilder();
        for (String gamePath : new String[]{settings.ets2GamePath, settings.atsGamePath}) {
            try {
                plugins.uninstallByRenamingToBackup(gamePath);
            } catch (IOException e) {
                errors.append(e.getMessage()).append('\n');
            }
        }
        if (firewall.exists()) {
            try {
                firewall.deleteAsAdministrator();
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

    private static Optional<Path> askUserForFolder(Component owner, String title) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(title);
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setAcceptAllFileFilterUsed(false);
        return chooser.showOpenDialog(owner) == JFileChooser.APPROVE_OPTION
                ? Optional.of(chooser.getSelectedFile().toPath()) : Optional.empty();
    }
}
