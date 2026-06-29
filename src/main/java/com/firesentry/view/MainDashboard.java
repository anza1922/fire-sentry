package com.firesentry.view;

import com.firesentry.config.AppContext;
import com.firesentry.model.User;
import com.firesentry.service.NotificationService;
import com.firesentry.view.panel.*;
import com.firesentry.view.theme.UITheme;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class MainDashboard extends JFrame {

    private static final Logger log = LoggerFactory.getLogger(MainDashboard.class);

    private final User loggedInUser;
    private final CardLayout cardLayout;
    private final JPanel contentPanel;
    private final AuditLogPanel auditLogPanel;
    private final NotificationService notificationService = AppContext.getNotification();
    private final List<JButton> sidebarButtons = new ArrayList<>();
    private final List<String> sidebarCardNames = new ArrayList<>();
    private final JPanel sidebar;
    private Timer sessionTimer;

    private static final String CARD_DASHBOARD   = "DASHBOARD";
    private static final String CARD_USER_MANAGEMENT = "USER_MANAGEMENT";
    private static final String CARD_FIRE_REPORT = "FIRE_REPORT";
    private static final String CARD_RISK_ANALYSIS = "RISK_ANALYSIS";
    private static final String CARD_PREDICTIVE_ANALYTICS = "PREDICTIVE_ANALYTICS";
    private static final String CARD_AUDIT_LOG   = "AUDIT_LOG";
    private static final String CARD_AI_ASSISTANT = "AI_ASSISTANT";
    private static final String CARD_SETTINGS    = "SETTINGS";

    public MainDashboard(User user) {
        super("Fire Sentry - Dashboard");
        this.loggedInUser = user;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 760);
        setLocationRelativeTo(null);
        getContentPane().setBackground(UITheme.BACKGROUND);
        setLayout(new BorderLayout());

        UITheme.setWindowIcon(this);
        add(buildHeader(), BorderLayout.NORTH);

        cardLayout = new CardLayout();
        contentPanel = new JPanel(cardLayout);
        contentPanel.setBackground(UITheme.BACKGROUND);

        // Dashboard — selalu ada
        contentPanel.add(new DashboardPanel(user), CARD_DASHBOARD);

        if (user.isAdmin()) {
            contentPanel.add(safePanel(CARD_USER_MANAGEMENT, () -> new UserManagementPanel(user)), CARD_USER_MANAGEMENT);
            contentPanel.add(safePanel(CARD_FIRE_REPORT, () -> new FireReportPanel(user, AppContext.AUDIT)), CARD_FIRE_REPORT);
            contentPanel.add(safePanel(CARD_RISK_ANALYSIS, RiskAnalysisPanel::new), CARD_RISK_ANALYSIS);
            contentPanel.add(safePanel(CARD_PREDICTIVE_ANALYTICS, PredictiveAnalyticsPanel::new), CARD_PREDICTIVE_ANALYTICS);
            AuditLogPanel alp = null;
            try { alp = new AuditLogPanel(); } catch (Exception e) { log.error("AuditLogPanel gagal", e); }
            auditLogPanel = alp;
            if (auditLogPanel != null) contentPanel.add(auditLogPanel, CARD_AUDIT_LOG);
            else contentPanel.add(safePanel(CARD_AUDIT_LOG, () -> null), CARD_AUDIT_LOG);
            contentPanel.add(safePanel(CARD_AI_ASSISTANT, AiAssistantPanel::new), CARD_AI_ASSISTANT);
            contentPanel.add(safePanel(CARD_SETTINGS, () -> new SettingsPanel(user, AppContext.AUDIT, AppContext.API)), CARD_SETTINGS);
        } else {
            contentPanel.add(safePanel(CARD_FIRE_REPORT, () -> new FireReportPanel(user, AppContext.AUDIT)), CARD_FIRE_REPORT);
            contentPanel.add(safePanel(CARD_RISK_ANALYSIS, RiskAnalysisPanel::new), CARD_RISK_ANALYSIS);
            contentPanel.add(safePanel(CARD_PREDICTIVE_ANALYTICS, PredictiveAnalyticsPanel::new), CARD_PREDICTIVE_ANALYTICS);
            contentPanel.add(safePanel(CARD_AI_ASSISTANT, AiAssistantPanel::new), CARD_AI_ASSISTANT);
            auditLogPanel = null;
        }

        sidebar = buildSidebar();
        add(sidebar, BorderLayout.WEST);
        add(contentPanel, BorderLayout.CENTER);

        showCard(CARD_DASHBOARD);

        AppContext.AUDIT.log(user, "LOGIN", "USER", user.getId(), "Masuk dashboard");
        SwingUtilities.invokeLater(() -> notificationService.showCriticalAlerts(this));

        startSessionMonitor();
    }

    /** Buat panel dengan error handling — jika gagal, tampilkan panel error daripada crash total. */
    private JPanel safePanel(String name, java.util.function.Supplier<JPanel> supplier) {
        try {
            JPanel p = supplier.get();
            return p != null ? p : errorPanel(name, "Panel returned null");
        } catch (Exception e) {
            log.error("Gagal membuat panel {}: {}", name, e.getMessage(), e);
            return errorPanel(name, e.getMessage());
        }
    }

    private JPanel errorPanel(String name, String message) {
        JPanel p = new JPanel(new java.awt.GridBagLayout());
        p.setBackground(UITheme.BACKGROUND);
        JLabel lbl = new JLabel("<html><center>⚠ Panel <b>" + name + "</b> gagal dimuat.<br><small>" +
                (message != null ? message.replace("<","&lt;") : "") + "</small></center></html>");
        lbl.setFont(UITheme.FONT_BODY);
        lbl.setForeground(UITheme.DANGER);
        lbl.setHorizontalAlignment(SwingConstants.CENTER);
        p.add(lbl);
        return p;
    }

    private void startSessionMonitor() {
        sessionTimer = new Timer(30000, e -> {
            if (AppContext.getCurrentUser() == null) {
                sessionTimer.stop();
                JOptionPane.showMessageDialog(this, "Sesi Anda telah berakhir. Silakan login kembali.",
                        "Session Expired", JOptionPane.WARNING_MESSAGE);
                handleLogout();
            }
        });
        sessionTimer.start();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UITheme.PRIMARY);
        header.setBorder(new EmptyBorder(14, 24, 14, 24));

        JPanel leftPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        leftPanel.setOpaque(false);
        JLabel iconLabel = new JLabel(UITheme.createFireIcon(24));
        leftPanel.add(iconLabel);
        JLabel title = new JLabel("FIRE SENTRY");
        title.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 18));
        title.setForeground(UITheme.TEXT_ON_PRIMARY);
        leftPanel.add(title);

        JPanel userBadge = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        userBadge.setOpaque(false);

        JLabel userInfo = new JLabel(loggedInUser.getFullName());
        userInfo.setFont(UITheme.FONT_BODY);
        userInfo.setForeground(UITheme.TEXT_ON_PRIMARY);

        JLabel roleBadge = new JLabel(loggedInUser.getRole());
        roleBadge.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 11));
        roleBadge.setForeground(UITheme.TEXT_ON_PRIMARY);
        roleBadge.setBorder(new EmptyBorder(4, 10, 4, 10));

        JButton logoutButton = UITheme.createHeaderButton("Logout");
        logoutButton.addActionListener(e -> handleLogout());

        userBadge.add(userInfo);
        userBadge.add(roleBadge);
        userBadge.add(logoutButton);

        header.add(leftPanel, BorderLayout.WEST);
        header.add(userBadge, BorderLayout.EAST);
        return header;
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(new EmptyBorder(20, 12, 20, 12));
        sidebar.setPreferredSize(new Dimension(240, 0));
        sidebar.setBackground(UITheme.SIDEBAR);

        JLabel menuLabel = new JLabel("  MENU");
        menuLabel.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 11));
        menuLabel.setForeground(new Color(150, 150, 150));
        menuLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        menuLabel.setBorder(new EmptyBorder(0, 8, 12, 0));
        sidebar.add(menuLabel);

        sidebar.add(createMenuButton("Dashboard", CARD_DASHBOARD));
        sidebar.add(Box.createVerticalStrut(4));

        if (loggedInUser.isAdmin()) {
            sidebar.add(createMenuButton("Manajemen User", CARD_USER_MANAGEMENT));
            sidebar.add(Box.createVerticalStrut(4));
            sidebar.add(createMenuButton("Data Laporan", CARD_FIRE_REPORT));
            sidebar.add(Box.createVerticalStrut(4));
            sidebar.add(createMenuButton("Analisis Risiko", CARD_RISK_ANALYSIS));
            sidebar.add(Box.createVerticalStrut(4));
            sidebar.add(createMenuButton("Analisis Prediktif", CARD_PREDICTIVE_ANALYTICS));
            sidebar.add(Box.createVerticalStrut(4));
            sidebar.add(createMenuButton("Audit Log", CARD_AUDIT_LOG));
            sidebar.add(Box.createVerticalStrut(4));
            sidebar.add(createMenuButton("AI Assistant", CARD_AI_ASSISTANT));
            sidebar.add(Box.createVerticalStrut(4));
            sidebar.add(createMenuButton("Pengaturan", CARD_SETTINGS));
        } else {
            sidebar.add(createMenuButton("Lapor Kebakaran", CARD_FIRE_REPORT));
            sidebar.add(Box.createVerticalStrut(4));
            sidebar.add(createMenuButton("Analisis Risiko", CARD_RISK_ANALYSIS));
            sidebar.add(Box.createVerticalStrut(4));
            sidebar.add(createMenuButton("Analisis Prediktif", CARD_PREDICTIVE_ANALYTICS));
            sidebar.add(Box.createVerticalStrut(4));
            sidebar.add(createMenuButton("AI Assistant", CARD_AI_ASSISTANT));
        }

        sidebar.add(Box.createVerticalGlue());
        JLabel footer = new JLabel("  v2.0.0 | API :" + AppContext.API.getPort());
        footer.setFont(UITheme.FONT_SMALL);
        footer.setForeground(new Color(120, 120, 120));
        footer.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(footer);
        return sidebar;
    }

    private JButton createMenuButton(String label, String cardName) {
        JButton button = UITheme.createSidebarButton(label);
        button.addActionListener(e -> {
            showCard(cardName);
            if (CARD_AUDIT_LOG.equals(cardName) && auditLogPanel != null) {
                auditLogPanel.loadLogs();
            }
        });
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                if (!cardName.equals(activeCard)) {
                    button.setBackground(UITheme.SIDEBAR_HOVER);
                }
            }
            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                if (!cardName.equals(activeCard)) {
                    button.setBackground(UITheme.SIDEBAR);
                }
            }
        });
        sidebarButtons.add(button);
        sidebarCardNames.add(cardName);
        return button;
    }

    private String activeCard = "";

    private void showCard(String cardName) {
        activeCard = cardName;
        cardLayout.show(contentPanel, cardName);
        for (int i = 0; i < sidebarButtons.size(); i++) {
            UITheme.setSidebarButtonActive(sidebarButtons.get(i), sidebarCardNames.get(i).equals(cardName));
        }
    }

    private void handleLogout() {
        if (sessionTimer != null) sessionTimer.stop();
        int confirm = JOptionPane.showConfirmDialog(this, "Yakin ingin logout?",
                "Konfirmasi Logout", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            AppContext.AUDIT.log(loggedInUser, "LOGOUT", "USER", loggedInUser.getId(), "Keluar aplikasi");
            notificationService.stopPolling();
            AppContext.clearSession();
            dispose();
            new LoginFrame().setVisible(true);
        }
    }
}
