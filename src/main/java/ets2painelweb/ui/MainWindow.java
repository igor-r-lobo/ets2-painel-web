package ets2painelweb.ui;

import ets2painelweb.config.AppConfig;
import ets2painelweb.config.Settings;
import ets2painelweb.keys.KeyService;
import ets2painelweb.telemetry.GameProcess;
import ets2painelweb.telemetry.TelemetryService;
import ets2painelweb.web.WebServer;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.List;

/**
 * Janela principal: status do jogo, endereco para abrir no celular/tablet,
 * escolha da interface de rede e log dos botoes. Minimiza para a bandeja.
 */
public final class MainWindow extends JFrame {

    private static final Color GREEN = new Color(0, 120, 40);
    private static final Color TEAL = new Color(0, 128, 128);
    private static final Color RED = new Color(240, 55, 30);
    private static final int MAX_LOG_LINES = 300;

    private final AppConfig config;
    private final Settings settings;
    private final TelemetryService telemetry;
    private final Runnable onReinstall;
    private final Runnable onUninstall;
    private final Runnable onExit;

    private final JLabel statusLabel = new JLabel(" ");
    private final JLabel ipLabel = new JLabel(" ");
    private final JComboBox<NetworkInfo> interfaces = new JComboBox<>();
    private final JLabel appUrl = link();
    private final JLabel apiUrl = link();
    private final JTextArea log = new JTextArea(12, 60);
    private TrayIcon trayIcon;
    private boolean trayHintShown;

    public MainWindow(AppConfig config, Settings settings, TelemetryService telemetry, KeyService keys,
                      Runnable onReinstall, Runnable onUninstall, Runnable onExit) {
        super("ETS2 Painel Web Telemetry Server " + AppConfig.version());
        this.config = config;
        this.settings = settings;
        this.telemetry = telemetry;
        this.onReinstall = onReinstall;
        this.onUninstall = onUninstall;
        this.onExit = onExit;

        Image icon = loadIcon();
        if (icon != null) setIconImage(icon);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { onExit.run(); }
            @Override public void windowIconified(WindowEvent e) { toTray(); }
        });

        setJMenuBar(menu());
        setContentPane(content());
        pack();
        setMinimumSize(new Dimension(560, 420));
        setLocationRelativeTo(null);

        keys.addListener(line -> SwingUtilities.invokeLater(() -> appendLog(line)));
        loadInterfaces();
        setupTray(icon);

        new Timer(1000, e -> updateStatus()).start();
        updateStatus();
        appendLog("Servidor iniciado na porta " + config.port() + ". Abra o endereco acima no celular ou tablet.");
        if (config.keysAnyWindow())
            appendLog("ATENCAO: KeysAnyWindow=true, as teclas vao para QUALQUER janela ativa (modo de teste).");
    }

    private JMenuBar menu() {
        JMenuBar bar = new JMenuBar();
        JMenu server = new JMenu("Servidor");
        server.add(item("Abrir painel no navegador", () -> open(appUrl.getText())));
        server.add(item("Abrir pasta do programa", () -> openFolder()));
        server.addSeparator();
        server.add(item("Reinstalar plugin do jogo...", onReinstall));
        server.add(item("Desinstalar (plugin e firewall)...", onUninstall));
        server.addSeparator();
        server.add(item("Sair", onExit));
        JMenu help = new JMenu("Ajuda");
        help.add(item("Leia-me", () -> open(config.home().resolve("README.md").toUri().toString())));
        help.add(item("Formato da telemetria (JSON)", () -> open(apiUrl.getText())));
        bar.add(server);
        bar.add(help);
        return bar;
    }

    private JPanel content() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel grid = new JPanel(new GridBagLayout());
        GridBagConstraints l = new GridBagConstraints();
        l.anchor = GridBagConstraints.WEST;
        l.insets = new Insets(3, 0, 3, 10);
        GridBagConstraints v = (GridBagConstraints) l.clone();
        v.gridx = 1;
        v.weightx = 1;
        v.fill = GridBagConstraints.HORIZONTAL;

        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD, 14f));
        row(grid, l, v, 0, "Status:", statusLabel);
        row(grid, l, v, 1, "Rede:", interfaces);
        row(grid, l, v, 2, "IP deste PC:", ipLabel);
        row(grid, l, v, 3, "Painel (celular/tablet):", appUrl);
        row(grid, l, v, 4, "API de telemetria:", apiUrl);
        p.add(grid, BorderLayout.NORTH);

        log.setEditable(false);
        log.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane sp = new JScrollPane(log);
        sp.setBorder(BorderFactory.createTitledBorder("Botoes do painel (teclas enviadas ao jogo)"));
        p.add(sp, BorderLayout.CENTER);

        interfaces.addActionListener(e -> onInterfaceChanged());
        return p;
    }

    private static void row(JPanel grid, GridBagConstraints l, GridBagConstraints v, int y, String label, JComponent c) {
        l.gridy = y;
        v.gridy = y;
        grid.add(new JLabel(label), l);
        grid.add(c, v);
    }

    private void loadInterfaces() {
        List<NetworkInfo> list = NetworkInfo.active();
        for (NetworkInfo n : list) interfaces.addItem(n);
        NetworkInfo chosen = list.stream().filter(n -> n.id().equals(settings.defaultNetworkInterface))
                .findFirst().orElse(list.get(0));
        interfaces.setSelectedItem(chosen);
        onInterfaceChanged();
    }

    private void onInterfaceChanged() {
        NetworkInfo n = (NetworkInfo) interfaces.getSelectedItem();
        if (n == null) return;
        String base = "http://" + n.ip() + ":" + config.port();
        appUrl.setText(base + "/");
        apiUrl.setText(base + WebServer.TELEMETRY_PATH);
        ipLabel.setText(n.ip());
        if (!n.id().equals(settings.defaultNetworkInterface)) {
            settings.defaultNetworkInterface = n.id();
            settings.save();
        }
        if (trayIcon != null) trayIcon.setToolTip("ETS2 Painel Web - " + base);
    }

    private void updateStatus() {
        String game = GameProcess.lastRunningGameName();
        switch (telemetry.status()) {
            case TEST_FILE -> setStatus("Usando dados de teste (Ets2TestTelemetry.json)", GREEN);
            case CONNECTED -> setStatus("Conectado ao jogo (" + game + ")", GREEN);
            case GAME_RUNNING -> setStatus("Jogo aberto (" + game + "), aguardando o plugin de telemetria", TEAL);
            default -> setStatus("Jogo nao esta rodando", RED);
        }
    }

    private void setStatus(String text, Color color) {
        if (!text.equals(statusLabel.getText())) {
            statusLabel.setText(text);
            statusLabel.setForeground(color);
        }
    }

    public void appendLog(String line) {
        log.append(line + "\n");
        int extra = log.getLineCount() - MAX_LOG_LINES;
        if (extra > 0) {
            try {
                log.replaceRange("", 0, log.getLineEndOffset(extra - 1));
            } catch (Exception ignored) {
            }
        }
        log.setCaretPosition(log.getDocument().getLength());
    }

    // ---------------- bandeja ----------------

    private void setupTray(Image icon) {
        if (!SystemTray.isSupported() || icon == null) return;
        PopupMenu menu = new PopupMenu();
        MenuItem open = new MenuItem("Abrir");
        open.addActionListener(e -> SwingUtilities.invokeLater(this::restore));
        MenuItem exit = new MenuItem("Sair");
        exit.addActionListener(e -> SwingUtilities.invokeLater(onExit));
        menu.add(open);
        menu.add(exit);
        trayIcon = new TrayIcon(icon, "ETS2 Painel Web", menu);
        trayIcon.setImageAutoSize(true);
        trayIcon.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() >= 2) SwingUtilities.invokeLater(MainWindow.this::restore);
            }
        });
        try {
            SystemTray.getSystemTray().add(trayIcon);
        } catch (AWTException e) {
            trayIcon = null;
        }
        onInterfaceChanged();
    }

    private void toTray() {
        if (trayIcon == null) return;
        setVisible(false);
        if (!trayHintShown) {
            trayIcon.displayMessage("ETS2 Painel Web", "Continua rodando aqui. Clique duas vezes para abrir.", TrayIcon.MessageType.INFO);
            trayHintShown = true;
        }
    }

    private void restore() {
        setVisible(true);
        setExtendedState(NORMAL);
        toFront();
    }

    public void removeTray() {
        if (trayIcon != null) SystemTray.getSystemTray().remove(trayIcon);
    }

    // ---------------- utilitarios ----------------

    private static JMenuItem item(String text, Runnable action) {
        JMenuItem i = new JMenuItem(text);
        i.addActionListener(e -> action.run());
        return i;
    }

    private static JLabel link() {
        JLabel l = new JLabel(" ");
        l.setForeground(new Color(0, 90, 200));
        l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        l.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { open(l.getText()); }
        });
        return l;
    }

    static void open(String url) {
        try {
            if (Desktop.isDesktopSupported()) Desktop.getDesktop().browse(URI.create(url.trim()));
        } catch (IOException | IllegalArgumentException ignored) {
        }
    }

    private void openFolder() {
        try {
            Desktop.getDesktop().open(config.home().toFile());
        } catch (IOException | RuntimeException ignored) {
        }
    }

    static Image loadIcon() {
        try (InputStream in = MainWindow.class.getResourceAsStream("/app-icon.png")) {
            return in == null ? null : ImageIO.read(in);
        } catch (IOException e) {
            return null;
        }
    }
}
