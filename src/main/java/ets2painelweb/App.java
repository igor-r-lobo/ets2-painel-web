package ets2painelweb;

import ets2painelweb.broadcast.Broadcaster;
import ets2painelweb.config.AppConfig;
import ets2painelweb.config.Settings;
import ets2painelweb.keys.KeyMap;
import ets2painelweb.keys.KeyService;
import ets2painelweb.keys.WindowsKeySender;
import ets2painelweb.setup.SetupFlow;
import ets2painelweb.telemetry.TelemetryService;
import ets2painelweb.ui.MainWindow;
import ets2painelweb.web.WebServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;

/**
 * ETS2 Painel Web Telemetry Server: telemetria do ETS2/ATS + botoes do painel em um so programa.
 *
 * Argumentos:
 *   -uninstall          remove o plugin dos jogos e a regra de firewall e sai
 *   --sem-janela        roda so no console (sem janela/bandeja e sem assistente de instalacao)
 *   --qualquer-janela   envia teclas para qualquer janela ativa (somente testes)
 *   --porta=N           usa outra porta (ex.: para comparar com o servidor antigo)
 *   --dados-teste       usa Ets2TestTelemetry.json em vez do jogo (criar/testar skins)
 */
public final class App {

    private static Logger log;

    private App() {}

    public static void main(String[] args) throws Exception {
        List<String> a = Arrays.asList(args);
        Path home = AppConfig.detectHome();
        System.setProperty("ets2painelweb.logfile", home.resolve("ets2-painel-web.log").toString());
        log = LoggerFactory.getLogger(App.class);
        log.info("Iniciando ETS2 Painel Web {} em {} (Java {}, {})", AppConfig.version(), home,
                System.getProperty("java.version"), System.getProperty("os.name"));

        AppConfig config = loadConfig(home, a);
        Settings settings = Settings.load(config.settingsFile());
        boolean headless = a.contains("--sem-janela") || java.awt.GraphicsEnvironment.isHeadless();

        if (!headless) {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
        }

        if (a.contains("-uninstall") || a.contains("--desinstalar")) {
            SwingUtilities.invokeAndWait(() -> new SetupFlow(config, settings).uninstall(null));
            System.exit(0);
        }

        if (!headless) {
            SetupFlow setup = new SetupFlow(config, settings);
            if (!setup.isComplete()) SwingUtilities.invokeAndWait(() -> setup.run(null, false));
        }

        TelemetryService telemetry = new TelemetryService(config);
        KeyMap keyMap;
        try {
            keyMap = KeyMap.load(config.keysFile());
        } catch (Exception e) {
            log.error("keys.json invalido, usando teclas padrao", e);
            keyMap = KeyMap.defaults();
        }
        KeyService keys = new KeyService(keyMap, new WindowsKeySender(), config);
        WebServer web = new WebServer(config, telemetry, keys);
        try {
            web.start(config.port());
        } catch (Exception e) {
            log.error("Falha ao abrir a porta {}", config.port(), e);
            fatal(headless, "Nao foi possivel abrir a porta " + config.port() + ".\n"
                    + "Ja existe outra copia do servidor (ou o servidor antigo) aberta?\n\n" + e.getMessage());
            return;
        }
        Broadcaster broadcaster = new Broadcaster(config, telemetry);
        broadcaster.start();

        Runnable shutdown = () -> {
            log.info("Encerrando");
            broadcaster.close();
            web.close();
            telemetry.close();
        };

        if (headless) {
            keys.addListener(System.out::println);
            Runtime.getRuntime().addShutdownHook(new Thread(shutdown));
            System.out.println("ETS2 Painel Web rodando na porta " + config.port() + ". Ctrl+C para sair.");
            for (var n : ets2painelweb.ui.NetworkInfo.active())
                System.out.println("   http://" + n.ip() + ":" + config.port() + "/   (" + n.name() + ")");
            return;
        }

        SwingUtilities.invokeLater(() -> {
            MainWindow[] win = new MainWindow[1];
            SetupFlow setup = new SetupFlow(config, settings);
            Runnable exit = () -> {
                win[0].removeTray();
                win[0].dispose();
                shutdown.run();
                System.exit(0);
            };
            win[0] = new MainWindow(config, settings, telemetry, keys,
                    () -> setup.run(win[0], true),
                    () -> {
                        int r = JOptionPane.showConfirmDialog(win[0],
                                "Remover o plugin de telemetria dos jogos e a regra de firewall?",
                                "Desinstalar", JOptionPane.YES_NO_OPTION);
                        if (r == JOptionPane.YES_OPTION) setup.uninstall(win[0]);
                    },
                    exit);
            win[0].setVisible(true);
        });
    }

    private static AppConfig loadConfig(Path home, List<String> args) throws Exception {
        AppConfig base = AppConfig.load(home);
        String port = args.stream().filter(s -> s.startsWith("--porta=")).map(s -> s.substring(8)).findFirst().orElse(null);
        boolean anyWindow = args.contains("--qualquer-janela");
        boolean testData = args.contains("--dados-teste");
        if (port == null && !anyWindow && !testData) return base;
        // reaplica as propriedades com as sobreposicoes da linha de comando
        Properties p = new Properties();
        try (var r = java.nio.file.Files.newBufferedReader(home.resolve("config").resolve("app.properties"))) {
            p.load(r);
        } catch (Exception ignored) {
        }
        if (port != null) p.setProperty("Port", port);
        if (anyWindow) p.setProperty("KeysAnyWindow", "true");
        if (testData) p.setProperty("UseTestTelemetry", "true");
        return AppConfig.of(home, p);
    }

    private static void fatal(boolean headless, String msg) {
        if (headless) {
            System.err.println(msg);
        } else {
            JOptionPane.showMessageDialog(null, msg, "ETS2 Painel Web", JOptionPane.ERROR_MESSAGE);
        }
        System.exit(1);
    }
}
