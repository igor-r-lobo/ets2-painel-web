package ets2painelweb;

import ets2painelweb.broadcast.TelemetryBroadcaster;
import ets2painelweb.config.AppConfig;
import ets2painelweb.config.PersistedSettings;
import ets2painelweb.keys.GameKeyPressService;
import ets2painelweb.keys.KeyActionWhitelist;
import ets2painelweb.keys.WindowsScancodeKeySender;
import ets2painelweb.setup.FirstRunSetup;
import ets2painelweb.telemetry.TelemetryJsonSource;
import ets2painelweb.ui.Ipv4NetworkInterface;
import ets2painelweb.ui.MainWindow;
import ets2painelweb.web.WebServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;

public final class App {

    public static final String ARG_UNINSTALL = "-uninstall";
    public static final String ARG_UNINSTALL_PT = "--desinstalar";
    public static final String ARG_CONSOLE_ONLY_NO_WINDOW = "--sem-janela";
    public static final String ARG_SEND_KEYS_TO_ANY_WINDOW = "--qualquer-janela";
    public static final String ARG_PORT_PREFIX = "--porta=";
    public static final String ARG_USE_TEST_TELEMETRY_FILE = "--dados-teste";

    private static Logger log;

    private App() {}

    public static void main(String[] args) throws Exception {
        List<String> arguments = Arrays.asList(args);
        Path programDirectory = AppConfig.detectProgramDirectory();
        System.setProperty("ets2painelweb.logfile", programDirectory.resolve("ets2-painel-web.log").toString());
        log = LoggerFactory.getLogger(App.class);
        log.info("Iniciando ETS2 Painel Web {} em {} (Java {}, {})", AppConfig.version(), programDirectory,
                System.getProperty("java.version"), System.getProperty("os.name"));

        AppConfig config = loadConfigWithCommandLineOverrides(programDirectory, arguments);
        PersistedSettings settings = PersistedSettings.load(config.settingsFile());
        boolean consoleOnly = arguments.contains(ARG_CONSOLE_ONLY_NO_WINDOW) || java.awt.GraphicsEnvironment.isHeadless();

        if (!consoleOnly) {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
        }

        if (arguments.contains(ARG_UNINSTALL) || arguments.contains(ARG_UNINSTALL_PT)) {
            SwingUtilities.invokeAndWait(() -> new FirstRunSetup(config, settings).uninstallPluginsAndFirewallRule(null));
            System.exit(0);
        }

        if (!consoleOnly) {
            FirstRunSetup setup = new FirstRunSetup(config, settings);
            if (!setup.isComplete()) SwingUtilities.invokeAndWait(() -> setup.installMissing(null, false));
        }

        TelemetryJsonSource telemetry = new TelemetryJsonSource(config);
        KeyActionWhitelist whitelist;
        try {
            whitelist = KeyActionWhitelist.load(config.keysFile());
        } catch (Exception e) {
            log.error("keys.json invalido, usando teclas padrao", e);
            whitelist = KeyActionWhitelist.defaults();
        }
        GameKeyPressService keys = new GameKeyPressService(whitelist, new WindowsScancodeKeySender(), config);
        WebServer web = new WebServer(config, telemetry, keys);
        try {
            web.start(config.port());
        } catch (Exception e) {
            log.error("Falha ao abrir a porta {}", config.port(), e);
            showFatalErrorAndExit(consoleOnly, "Nao foi possivel abrir a porta " + config.port() + ".\n"
                    + "Ja existe outro programa (ou outra copia deste) usando a porta?\n\n" + e.getMessage());
            return;
        }
        TelemetryBroadcaster broadcaster = new TelemetryBroadcaster(config, telemetry);
        broadcaster.start();

        Runnable shutdown = () -> {
            log.info("Encerrando");
            broadcaster.close();
            web.close();
            telemetry.close();
        };

        if (consoleOnly) {
            keys.addKeyPressLogListener(System.out::println);
            Runtime.getRuntime().addShutdownHook(new Thread(shutdown));
            System.out.println("ETS2 Painel Web rodando na porta " + config.port() + ". Ctrl+C para sair.");
            for (var network : Ipv4NetworkInterface.listActiveLocalNetworkFirst())
                System.out.println("   http://" + network.ip() + ":" + config.port() + "/   (" + network.name() + ")");
            return;
        }

        SwingUtilities.invokeLater(() -> {
            MainWindow[] window = new MainWindow[1];
            FirstRunSetup setup = new FirstRunSetup(config, settings);
            Runnable exit = () -> {
                window[0].removeTrayIcon();
                window[0].dispose();
                shutdown.run();
                System.exit(0);
            };
            window[0] = new MainWindow(config, settings, telemetry, keys,
                    () -> setup.installMissing(window[0], true),
                    () -> {
                        int answer = JOptionPane.showConfirmDialog(window[0],
                                "Remover o plugin de telemetria dos jogos e a regra de firewall?",
                                "Desinstalar", JOptionPane.YES_NO_OPTION);
                        if (answer == JOptionPane.YES_OPTION) setup.uninstallPluginsAndFirewallRule(window[0]);
                    },
                    exit);
            window[0].setVisible(true);
        });
    }

    private static AppConfig loadConfigWithCommandLineOverrides(Path programDirectory, List<String> arguments) throws Exception {
        AppConfig fromFile = AppConfig.loadFromProgramDirectory(programDirectory);
        String port = arguments.stream().filter(s -> s.startsWith(ARG_PORT_PREFIX))
                .map(s -> s.substring(ARG_PORT_PREFIX.length())).findFirst().orElse(null);
        boolean anyWindow = arguments.contains(ARG_SEND_KEYS_TO_ANY_WINDOW);
        boolean testData = arguments.contains(ARG_USE_TEST_TELEMETRY_FILE);
        if (port == null && !anyWindow && !testData) return fromFile;

        Properties properties = new Properties();
        try (var reader = Files.newBufferedReader(AppConfig.propertiesFile(programDirectory))) {
            properties.load(reader);
        } catch (Exception ignored) {
        }
        if (port != null) properties.setProperty("Port", port);
        if (anyWindow) properties.setProperty("KeysAnyWindow", "true");
        if (testData) properties.setProperty("UseTestTelemetry", "true");
        return AppConfig.fromProperties(programDirectory, properties);
    }

    private static void showFatalErrorAndExit(boolean consoleOnly, String message) {
        if (consoleOnly) {
            System.err.println(message);
        } else {
            JOptionPane.showMessageDialog(null, message, "ETS2 Painel Web", JOptionPane.ERROR_MESSAGE);
        }
        System.exit(1);
    }
}
