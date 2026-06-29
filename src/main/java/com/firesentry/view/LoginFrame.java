package com.firesentry.view;

import com.firesentry.config.AppContext;
import com.firesentry.dao.UserDAO;
import com.firesentry.model.User;
import com.firesentry.service.LoginRateLimiter;
import com.firesentry.view.theme.UITheme;
import com.firesentry.util.I18n;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;

public class LoginFrame extends JFrame {

    private static final Logger log = LoggerFactory.getLogger(LoginFrame.class);

    private final JTextField usernameField;
    private final JPasswordField passwordField;
    private final UserDAO userDAO;
    private final LoginRateLimiter rateLimiter;

    public LoginFrame() {
        super("Fire Sentry - Login");
        this.userDAO = new UserDAO();
        this.rateLimiter = LoginRateLimiter.getInstance();

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(780, 460);
        setLocationRelativeTo(null);
        setResizable(false);
        getContentPane().setBackground(UITheme.BACKGROUND);
        UITheme.setWindowIcon(this);

        usernameField = new JTextField(20);
        passwordField = new JPasswordField(20);
        UITheme.styleTextField(usernameField);
        UITheme.stylePasswordField(passwordField);

        JPanel root = new JPanel(new GridLayout(1, 2));
        root.add(buildBrandingPanel());
        root.add(buildLoginPanel());
        add(root);
    }

    private JPanel buildBrandingPanel() {
        JPanel panel = UITheme.createBrandedPanel();
        panel.setLayout(new GridBagLayout());

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        JLabel iconLabel = new JLabel(UITheme.createFireIcon(56));
        iconLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel titleLabel = new JLabel("FIRE SENTRY");
        titleLabel.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 28));
        titleLabel.setForeground(UITheme.TEXT_ON_PRIMARY);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitleLabel = new JLabel(I18n.get("app.subtitle"));
        subtitleLabel.setFont(UITheme.FONT_SUBHEADING);
        subtitleLabel.setForeground(new Color(255, 255, 255, 210));
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        content.add(iconLabel);

        JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        titlePanel.setOpaque(false);
        titlePanel.add(new JLabel(UITheme.createFireIcon(32)));
        titlePanel.add(titleLabel);
        content.add(Box.createVerticalStrut(12));
        content.add(titlePanel);
        content.add(Box.createVerticalStrut(8));
        content.add(subtitleLabel);

        panel.add(content);
        return panel;
    }

    private JPanel buildLoginPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(UITheme.SURFACE);
        panel.setBorder(new EmptyBorder(48, 48, 48, 48));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        gbc.insets = new Insets(0, 0, 12, 0);

        JLabel welcomeLabel = new JLabel(I18n.get("login.title"));
        welcomeLabel.setFont(UITheme.FONT_TITLE);
        welcomeLabel.setForeground(UITheme.TEXT_PRIMARY);
        gbc.gridy = 0;
        panel.add(welcomeLabel, gbc);

        JLabel instructionLabel = new JLabel(I18n.get("login.subtitle"));
        instructionLabel.setFont(UITheme.FONT_SUBHEADING);
        instructionLabel.setForeground(UITheme.TEXT_SECONDARY);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 24, 0);
        panel.add(instructionLabel, gbc);

        gbc.insets = new Insets(0, 0, 6, 0);
        gbc.gridy = 2;
        panel.add(createFieldLabel(I18n.get("login.username")), gbc);

        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 16, 0);
        panel.add(usernameField, gbc);

        gbc.insets = new Insets(0, 0, 6, 0);
        gbc.gridy = 4;
        panel.add(createFieldLabel(I18n.get("login.password")), gbc);

        gbc.gridy = 5;
        gbc.insets = new Insets(0, 0, 24, 0);
        panel.add(passwordField, gbc);

        JButton loginButton = UITheme.createPrimaryButton(I18n.get("login.button"));
        loginButton.addActionListener(e -> handleLogin());
        passwordField.addActionListener(e -> handleLogin());
        gbc.gridy = 6;
        gbc.insets = new Insets(0, 0, 16, 0);
        panel.add(loginButton, gbc);

        JLabel hintLabel = new JLabel(I18n.get("login.forgot"));
        hintLabel.setFont(UITheme.FONT_SMALL);
        hintLabel.setForeground(UITheme.TEXT_SECONDARY);
        hintLabel.setHorizontalAlignment(SwingConstants.CENTER);
        gbc.gridy = 7;
        gbc.insets = new Insets(0, 0, 0, 0);
        panel.add(hintLabel, gbc);

        return panel;
    }

    private JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 12));
        label.setForeground(UITheme.TEXT_PRIMARY);
        return label;
    }

    private void handleLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, I18n.get("login.empty"),
                    "Input tidak lengkap", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (rateLimiter.isBlocked(username)) {
            long remaining = rateLimiter.getBlockRemainingSeconds(username);
            JOptionPane.showMessageDialog(this,
                    I18n.get("login.blocked", remaining),
                    "Akun Diblokir", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Nonaktifkan tombol login supaya tidak double-click
        JButton src = null;
        Component focused = getFocusOwner();
        // Disable semua interaksi sementara
        this.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.WAIT_CURSOR));

        try {
            log.info("Mencoba login: {}", username);
            User user = userDAO.login(username, password);

            if (user == null) {
                rateLimiter.recordFailed(username);
                JOptionPane.showMessageDialog(this, I18n.get("login.failed"),
                        "Login gagal", JOptionPane.ERROR_MESSAGE);
                passwordField.setText("");
                return;
            }

            log.info("Login berhasil: {} ({})", username, user.getRole());
            rateLimiter.reset(username);
            AppContext.setCurrentUser(user);

            log.info("Membuka MainDashboard...");
            MainDashboard dashboard = new MainDashboard(user);
            log.info("MainDashboard berhasil dibuat, menampilkan...");
            dashboard.setVisible(true);
            log.info("MainDashboard visible, menutup LoginFrame");
            this.dispose();

        } catch (SQLException ex) {
            log.error("SQL error saat login", ex);
            JOptionPane.showMessageDialog(this,
                    "Tidak dapat terhubung ke database.\nDetail: " + ex.getMessage(),
                    "Kesalahan Database", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            log.error("Error tak terduga saat login/buka dashboard", ex);
            AppContext.clearSession();
            JOptionPane.showMessageDialog(this,
                    "Gagal membuka dashboard.\n\n" + ex.getClass().getSimpleName() + ": " + ex.getMessage(),
                    "Kesalahan Aplikasi", JOptionPane.ERROR_MESSAGE);
        } finally {
            this.setCursor(java.awt.Cursor.getDefaultCursor());
        }
    }
}
