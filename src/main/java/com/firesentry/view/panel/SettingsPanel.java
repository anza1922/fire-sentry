package com.firesentry.view.panel;

import com.firesentry.config.AppContext;
import com.firesentry.controller.RestApiServer;
import com.firesentry.dao.ApiKeyDAO;
import com.firesentry.dao.UserDAO;
import com.firesentry.model.User;
import com.firesentry.service.AuditService;
import com.firesentry.service.BackupService;
import com.firesentry.service.ReportSchedulerService;
import com.firesentry.view.theme.UITheme;
import com.firesentry.util.I18n;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;

public class SettingsPanel extends JPanel {

    private final User currentUser;
    private final AuditService auditService;
    private final BackupService backupService = new BackupService();
    private final UserDAO userDAO = new UserDAO();
    private final RestApiServer apiServer;

    private final JLabel lastBackupLabel = new JLabel(I18n.get("settings.backup_last"));
    private final JLabel apiStatusLabel = new JLabel();
    private final JLabel schedulerStatusLabel = new JLabel();

    public SettingsPanel(User currentUser, AuditService auditService, RestApiServer apiServer) {
        this.currentUser = currentUser;
        this.auditService = auditService;
        this.apiServer = apiServer;

        setLayout(new BorderLayout(0, 16));
        setBackground(UITheme.BACKGROUND);
        setBorder(new EmptyBorder(24, 28, 24, 28));

        add(UITheme.createPageHeader(I18n.get("settings.title"),
                I18n.get("settings.subtitle")), BorderLayout.NORTH);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        content.add(buildBackupCard());
        content.add(Box.createVerticalStrut(16));
        content.add(buildPasswordCard());
        content.add(Box.createVerticalStrut(16));
        content.add(buildSchedulerCard());
        content.add(Box.createVerticalStrut(16));
        content.add(buildDarkModeCard());
        content.add(Box.createVerticalStrut(16));
        content.add(buildApiCard());
        content.add(Box.createVerticalStrut(16));
        content.add(buildAiApiKeyCard());
        content.add(Box.createVerticalStrut(16));
        content.add(buildApiKeyManagementCard());
        content.add(Box.createVerticalStrut(16));
        content.add(buildEmailNotificationCard());
        content.add(Box.createVerticalStrut(16));
        content.add(buildTelegramNotificationCard());
        content.add(Box.createVerticalStrut(16));
        content.add(buildFolderCard());

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UITheme.BACKGROUND);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);

        updateApiStatus();
    }

    private JPanel buildBackupCard() {
        JPanel card = createCardShell(I18n.get("settings.backup"),
                I18n.get("settings.backup_desc"));

        JButton backupBtn = UITheme.createPrimaryButton(I18n.get("settings.backup_btn"));
        backupBtn.addActionListener(e -> handleBackup());

        lastBackupLabel.setFont(UITheme.FONT_SMALL);
        lastBackupLabel.setForeground(UITheme.TEXT_SECONDARY);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);
        actions.add(backupBtn);
        actions.add(lastBackupLabel);
        card.add(actions, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildApiCard() {
        JPanel card = createCardShell(I18n.get("settings.api"),
                I18n.get("settings.api_desc"));

        apiStatusLabel.setFont(UITheme.FONT_BODY);
        updateApiStatus();

        JTextArea endpoints = new JTextArea(
                "GET  http://localhost:" + apiServer.getPort() + "/api/health\n" +
                "GET  http://localhost:" + apiServer.getPort() + "/api/reports\n" +
                "GET  http://localhost:" + apiServer.getPort() + "/api/reports/{id}\n" +
                "POST http://localhost:" + apiServer.getPort() + "/api/reports\n" +
                "PUT  http://localhost:" + apiServer.getPort() + "/api/reports/{id}/status?status=DIPROSES"
        );
        endpoints.setEditable(false);
        endpoints.setFont(new Font("Consolas", Font.PLAIN, 12));
        endpoints.setBackground(new Color(248, 249, 250));
        endpoints.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        body.add(apiStatusLabel);
        body.add(Box.createVerticalStrut(8));
        body.add(endpoints);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildAiApiKeyCard() {
        JPanel card = createCardShell("🤖 AI Assistant (ARIA)",
                "Masukkan Groq API key untuk mengaktifkan fitur AI. Dapatkan key gratis di console.groq.com");
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 220));

        // Show masked current key
        String currentKey = AppContext.loadApiKey();
        String masked = currentKey.isBlank() ? "" : currentKey.substring(0, Math.min(6, currentKey.length())) + "••••••••••••";

        JLabel statusLbl = new JLabel();
        statusLbl.setFont(UITheme.FONT_SMALL);
        if (currentKey.isBlank()) {
            statusLbl.setText("Status: Belum dikonfigurasi");
            statusLbl.setForeground(UITheme.WARNING);
        } else {
            statusLbl.setText("Status: ✓ API key tersimpan (" + masked + ")");
            statusLbl.setForeground(UITheme.SUCCESS);
        }

        JPasswordField keyField = new JPasswordField(32);
        UITheme.stylePasswordField(keyField);
        keyField.setToolTipText("Paste Groq API key Anda di sini");

        JButton saveBtn = UITheme.createPrimaryButton("Simpan Key");
        saveBtn.setPreferredSize(new Dimension(130, 36));
        saveBtn.addActionListener(e -> {
            String newKey = new String(keyField.getPassword()).trim();
            if (newKey.isBlank()) {
                JOptionPane.showMessageDialog(this, "API key tidak boleh kosong.",
                        "Input Kosong", JOptionPane.WARNING_MESSAGE);
                return;
            }
            AppContext.setAiApiKey(newKey);
            keyField.setText("");
            String m2 = newKey.substring(0, Math.min(6, newKey.length())) + "••••••••••••";
            statusLbl.setText("Status: ✓ API key tersimpan (" + m2 + ")");
            statusLbl.setForeground(UITheme.SUCCESS);
            JOptionPane.showMessageDialog(this,
                    "API key berhasil disimpan!\nBuka menu \"AI Assistant\" untuk mulai menggunakan ARIA.",
                    "Berhasil", JOptionPane.INFORMATION_MESSAGE);
        });

        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row.setOpaque(false);
        row.add(new JLabel("Groq API Key:"));
        row.add(keyField);
        row.add(saveBtn);

        JLabel hint = new JLabel("<html><i>Tip: Menggunakan model Llama 3 (8B) yang 100% gratis dan super cepat.</i></html>");
        hint.setFont(UITheme.FONT_SMALL);
        hint.setForeground(UITheme.TEXT_SECONDARY);

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        body.add(statusLbl);
        body.add(Box.createVerticalStrut(8));
        body.add(row);
        body.add(Box.createVerticalStrut(6));
        body.add(hint);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildFolderCard() {
        JPanel card = createCardShell(I18n.get("settings.folders"),
                I18n.get("settings.folders_desc"));

        JTextArea info = new JTextArea(
                "Foto bukti : uploads/photos/\n" +
                "Export     : exports/\n" +
                "Backup     : backups/"
        );
        info.setEditable(false);
        info.setFont(new Font("Consolas", Font.PLAIN, 12));
        info.setBackground(new Color(248, 249, 250));
        info.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));
        card.add(info, BorderLayout.CENTER);
        return card;
    }

    private JPanel createCardShell(String title, String desc) {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(UITheme.SURFACE);
        card.setBorder(UITheme.cardBorder());
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 260));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 15));
        JLabel descLabel = new JLabel(desc);
        descLabel.setFont(UITheme.FONT_SMALL);
        descLabel.setForeground(UITheme.TEXT_SECONDARY);

        JPanel header = new JPanel(new BorderLayout(0, 4));
        header.setOpaque(false);
        header.add(titleLabel, BorderLayout.NORTH);
        header.add(descLabel, BorderLayout.CENTER);
        card.add(header, BorderLayout.NORTH);
        return card;
    }

    private void handleBackup() {
        try {
            Path file = backupService.backupDatabase(Path.of("backups"));
            lastBackupLabel.setText(I18n.get("settings.backup_success", file.getFileName()));
            auditService.log(currentUser, "BACKUP_DB", "DATABASE", null, file.toString());
            JOptionPane.showMessageDialog(this, "Backup berhasil disimpan:\n" + file.toAbsolutePath(),
                    "Backup Berhasil", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Backup gagal:\n" + ex.getMessage(),
                    "Kesalahan", JOptionPane.ERROR_MESSAGE);
        }
    }

    private JPanel buildPasswordCard() {
        JPanel card = createCardShell(I18n.get("settings.password"),
                I18n.get("settings.password_desc"));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 240));

        JPasswordField oldPass   = new JPasswordField(18);
        JPasswordField newPass   = new JPasswordField(18);
        JPasswordField confirmPass = new JPasswordField(18);
        UITheme.stylePasswordField(oldPass);
        UITheme.stylePasswordField(newPass);
        UITheme.stylePasswordField(confirmPass);

        JPanel form = new JPanel(new GridLayout(3, 2, 8, 8));
        form.setOpaque(false);
        form.add(fieldLabel(I18n.get("settings.password_old"))); form.add(oldPass);
        form.add(fieldLabel(I18n.get("settings.password_new"))); form.add(newPass);
        form.add(fieldLabel(I18n.get("settings.password_confirm"))); form.add(confirmPass);

        JButton changeBtn = UITheme.createPrimaryButton(I18n.get("settings.password_btn"));
        changeBtn.setPreferredSize(new Dimension(160, 36));
        changeBtn.addActionListener(e -> handleChangePassword(oldPass, newPass, confirmPass));

        JPanel body = new JPanel(new BorderLayout(0, 10));
        body.setOpaque(false);
        body.add(form, BorderLayout.CENTER);
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        btnRow.setOpaque(false);
        btnRow.add(changeBtn);
        body.add(btnRow, BorderLayout.SOUTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private void handleChangePassword(JPasswordField oldPass, JPasswordField newPass, JPasswordField confirmPass) {
        char[] oldChars  = oldPass.getPassword();
        char[] newChars  = newPass.getPassword();
        char[] confChars = confirmPass.getPassword();

        String oldPw  = new String(oldChars);
        String newPw  = new String(newChars);
        String confPw = new String(confChars);

        java.util.Arrays.fill(oldChars,  '\0');
        java.util.Arrays.fill(newChars,  '\0');
        java.util.Arrays.fill(confChars, '\0');

        if (oldPw.isEmpty() || newPw.isEmpty() || confPw.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Semua field wajib diisi.",
                    "Input Tidak Lengkap", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!newPw.equals(confPw)) {
            JOptionPane.showMessageDialog(this, "Password baru dan konfirmasi tidak cocok.",
                    "Tidak Cocok", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (newPw.length() < 8) {
            JOptionPane.showMessageDialog(this, "Password baru minimal 8 karakter.",
                    "Terlalu Pendek", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!newPw.matches(".*[A-Z].*")) {
            JOptionPane.showMessageDialog(this, "Password baru harus mengandung minimal 1 huruf kapital.",
                    "Password Lemah", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!newPw.matches(".*[0-9].*")) {
            JOptionPane.showMessageDialog(this, "Password baru harus mengandung minimal 1 angka.",
                    "Password Lemah", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            User verified = userDAO.login(currentUser.getUsername(), oldPw);
            if (verified == null) {
                JOptionPane.showMessageDialog(this, "Password lama salah.",
                        "Gagal", JOptionPane.ERROR_MESSAGE);
                return;
            }
            User updated = new User();
            updated.setId(currentUser.getId());
            updated.setFullName(currentUser.getFullName());
            updated.setRole(currentUser.getRole());
            updated.setStatus(currentUser.getStatus());
            userDAO.updateUser(updated, newPw);
            auditService.log(currentUser, "GANTI_PASSWORD", "USER", currentUser.getId(), "Password diubah");
            oldPass.setText(""); newPass.setText(""); confirmPass.setText("");
            JOptionPane.showMessageDialog(this, "Password berhasil diubah.",
                    "Berhasil", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Gagal mengubah password:\n" + ex.getMessage(),
                    "Kesalahan Database", JOptionPane.ERROR_MESSAGE);
        }
    }

    private JPanel buildSchedulerCard() {
        JPanel card = createCardShell(I18n.get("settings.scheduler"),
                I18n.get("settings.scheduler_desc"));

        updateSchedulerStatus();
        schedulerStatusLabel.setFont(UITheme.FONT_SMALL);

        JButton startDaily  = UITheme.createSecondaryButton(I18n.get("settings.scheduler_daily"));
        JButton startWeekly = UITheme.createSecondaryButton(I18n.get("settings.scheduler_weekly"));
        JButton stopBtn     = UITheme.createSecondaryButton(I18n.get("settings.scheduler_stop"));
        stopBtn.setForeground(UITheme.DANGER);

        startDaily.addActionListener(e -> {
            ReportSchedulerService.getInstance().startDaily();
            updateSchedulerStatus();
            auditService.log(currentUser, "SCHEDULER_DAILY", "SYSTEM", null, "Scheduler harian diaktifkan");
        });
        startWeekly.addActionListener(e -> {
            ReportSchedulerService.getInstance().startWeekly();
            updateSchedulerStatus();
            auditService.log(currentUser, "SCHEDULER_WEEKLY", "SYSTEM", null, "Scheduler mingguan diaktifkan");
        });
        stopBtn.addActionListener(e -> {
            ReportSchedulerService.getInstance().stop();
            updateSchedulerStatus();
            auditService.log(currentUser, "SCHEDULER_STOP", "SYSTEM", null, "Scheduler dihentikan");
        });

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        body.add(schedulerStatusLabel);
        body.add(Box.createVerticalStrut(8));
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btnRow.setOpaque(false);
        btnRow.add(startDaily);
        btnRow.add(startWeekly);
        btnRow.add(stopBtn);
        body.add(btnRow);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private void updateSchedulerStatus() {
        boolean running = ReportSchedulerService.getInstance().isRunning();
        String mode = ReportSchedulerService.getInstance().getMode();
        if (running) {
            schedulerStatusLabel.setText(I18n.get("settings.scheduler_status", "AKTIF (" + mode + ")"));
            schedulerStatusLabel.setForeground(UITheme.SUCCESS);
        } else {
            schedulerStatusLabel.setText(I18n.get("settings.scheduler_status", "TIDAK AKTIF"));
            schedulerStatusLabel.setForeground(UITheme.TEXT_SECONDARY);
        }
    }

    private JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(UITheme.FONT_BODY);
        l.setForeground(UITheme.TEXT_SECONDARY);
        return l;
    }

    // ── Dark Mode Toggle ──────────────────────────────────────────────────
    private JPanel buildDarkModeCard() {
        JPanel card = createCardShell("🌙 Tampilan",
                "Pilih tema tampilan aplikasi");
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));

        boolean current = UITheme.isDarkMode();
        JToggleButton toggle = new JToggleButton(current ? "Mode Gelap: ON" : "Mode Gelap: OFF", current) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = isSelected()
                        ? new Color(38, 38, 50)
                        : new Color(240, 242, 255);
                Color fg = isSelected() ? Color.WHITE : UITheme.TEXT_PRIMARY;
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.setColor(isSelected() ? new Color(100, 100, 150) : UITheme.BORDER);
                g2.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 8, 8);
                g2.setColor(fg);
                g2.setFont(UITheme.FONT_BUTTON);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(getText(), (getWidth()-fm.stringWidth(getText()))/2,
                        (getHeight()+fm.getAscent()-fm.getDescent())/2);
                g2.dispose();
            }
        };
        toggle.setFont(UITheme.FONT_BUTTON);
        toggle.setFocusPainted(false);
        toggle.setBorderPainted(false);
        toggle.setContentAreaFilled(false);
        toggle.setPreferredSize(new Dimension(180, 40));
        toggle.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        toggle.addActionListener(e -> {
            boolean dark = toggle.isSelected();
            UITheme.setDarkMode(dark);
            toggle.setText(dark ? "Mode Gelap: ON" : "Mode Gelap: OFF");
            toggle.repaint();
            // Simpan preferensi
            java.io.File f = new java.io.File(
                    System.getProperty("user.home") + java.io.File.separator +
                    ".fire-sentry" + java.io.File.separator + "preferences.properties");
            java.util.Properties p = new java.util.Properties();
            if (f.exists()) {
                try (java.io.InputStream in = new java.io.FileInputStream(f)) { p.load(in); }
                catch (Exception ex) { /* ignore */ }
            }
            p.setProperty("dark_mode", String.valueOf(dark));
            try {
                f.getParentFile().mkdirs();
                try (java.io.OutputStream out = new java.io.FileOutputStream(f)) {
                    p.store(out, "Fire Sentry Preferences");
                }
            } catch (Exception ex) { /* ignore */ }
            // Refresh seluruh UI — perlu restart semua window
            Window topWindow = SwingUtilities.getWindowAncestor(this);
            if (topWindow != null) {
                SwingUtilities.updateComponentTreeUI(topWindow);
            }
            JOptionPane.showMessageDialog(this,
                    "Tema berhasil diubah ke " + (dark ? "Mode Gelap" : "Mode Terang") + ".\n" +
                    "Beberapa komponen mungkin perlu restart aplikasi untuk tampil penuh.",
                    "Tema Diubah", JOptionPane.INFORMATION_MESSAGE);
        });

        JLabel hint = new JLabel("Preferensi akan disimpan dan diterapkan saat aplikasi dibuka kembali.");
        hint.setFont(UITheme.FONT_SMALL);
        hint.setForeground(UITheme.TEXT_SECONDARY);

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        btnRow.setOpaque(false);
        btnRow.add(toggle);
        body.add(btnRow);
        body.add(Box.createVerticalStrut(6));
        body.add(hint);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    // ── REST API Key Management ───────────────────────────────────────────
    private JPanel buildApiKeyManagementCard() {
        JPanel card = createCardShell("🔑 Manajemen REST API Key",
                "Generate dan kelola API key untuk akses REST API dari aplikasi mobile/eksternal");
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 320));

        ApiKeyDAO apiKeyDAO = new ApiKeyDAO();

        // Tabel key
        String[] cols = {"Nama", "Key (masked)", "Status", "Dibuat"};
        javax.swing.table.DefaultTableModel model = new javax.swing.table.DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable keyTable = new JTable(model);
        UITheme.styleTable(keyTable);
        keyTable.getColumnModel().getColumn(0).setPreferredWidth(120);
        keyTable.getColumnModel().getColumn(1).setPreferredWidth(200);
        keyTable.getColumnModel().getColumn(2).setPreferredWidth(70);
        keyTable.getColumnModel().getColumn(3).setPreferredWidth(140);
        keyTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        // Status renderer
        keyTable.getColumnModel().getColumn(2).setCellRenderer(new javax.swing.table.DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v,
                    boolean sel, boolean foc, int r, int c) {
                super.getTableCellRendererComponent(t, v, sel, foc, r, c);
                setHorizontalAlignment(CENTER);
                boolean active = "Aktif".equals(v);
                setForeground(sel ? UITheme.TEXT_PRIMARY : (active ? UITheme.SUCCESS : UITheme.DANGER));
                setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 11));
                return this;
            }
        });

        JScrollPane tableScroll = new JScrollPane(keyTable);
        tableScroll.setBorder(new javax.swing.border.LineBorder(UITheme.BORDER));
        tableScroll.setPreferredSize(new Dimension(0, 120));

        // Refresh helper
        Runnable refreshTable = () -> {
            model.setRowCount(0);
            try {
                for (ApiKeyDAO.ApiKey k : apiKeyDAO.getAll()) {
                    String masked = k.key().length() > 8
                            ? k.key().substring(0, 8) + "••••••••••••" + k.key().substring(k.key().length() - 4)
                            : "••••••••";
                    model.addRow(new Object[]{k.name(), masked, k.active() ? "Aktif" : "Nonaktif",
                            k.createdAt() != null ? k.createdAt().substring(0, 16) : "-"});
                }
            } catch (Exception ex) { /* DB tidak terhubung saat dev */ }
        };
        refreshTable.run();

        // Form generate key baru
        JTextField keyNameField = new JTextField(16);
        UITheme.styleTextField(keyNameField);
        keyNameField.setToolTipText("Nama untuk identifikasi key (cth: Mobile App, Tablet Posko)");

        JButton generateBtn = UITheme.createPrimaryButton("Generate Key");
        generateBtn.setPreferredSize(new Dimension(130, 36));
        generateBtn.addActionListener(e -> {
            String name = keyNameField.getText().trim();
            if (name.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Masukkan nama untuk API key ini.",
                        "Nama Kosong", JOptionPane.WARNING_MESSAGE);
                return;
            }
            // Generate random secure key (32 bytes hex)
            byte[] bytes = new byte[32];
            new java.security.SecureRandom().nextBytes(bytes);
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) sb.append(String.format("%02x", b));
            String newKey = "fs_" + sb;

            try {
                apiKeyDAO.create(newKey, name);
                // Set ke RestApiServer juga agar langsung berlaku (gunakan key terakhir)
                AppContext.API.setApiKey(newKey);
                auditService.log(currentUser, "CREATE_API_KEY", "SYSTEM", null, "Key: " + name);

                // Tampilkan key sekali — setelah ini tidak bisa dilihat lagi
                JTextArea keyDisplay = new JTextArea(newKey);
                keyDisplay.setEditable(false);
                keyDisplay.setFont(new Font("Consolas", Font.BOLD, 12));
                keyDisplay.setBackground(new Color(240, 255, 240));
                keyDisplay.setBorder(new javax.swing.border.EmptyBorder(8, 8, 8, 8));
                JOptionPane.showMessageDialog(this,
                        new Object[]{"API Key berhasil dibuat. Salin sekarang — tidak akan ditampilkan lagi!\n", keyDisplay},
                        "Key Baru Dibuat ✓", JOptionPane.INFORMATION_MESSAGE);

                keyNameField.setText("");
                refreshTable.run();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Gagal membuat key:\n" + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        JButton revokeBtn = UITheme.createSecondaryButton("Cabut Key");
        revokeBtn.setForeground(UITheme.DANGER);
        revokeBtn.setPreferredSize(new Dimension(110, 36));
        revokeBtn.addActionListener(e -> {
            int row = keyTable.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this, "Pilih key dari tabel terlebih dahulu.",
                        "Belum Dipilih", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int confirm = JOptionPane.showConfirmDialog(this,
                    "Cabut API key \"" + model.getValueAt(row, 0) + "\"?\nKey tidak dapat digunakan lagi.",
                    "Konfirmasi Cabut", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (confirm != JOptionPane.YES_OPTION) return;
            try {
                // Ambil ID dari list (row index sesuai urutan)
                List<ApiKeyDAO.ApiKey> keys = apiKeyDAO.getAll();
                if (row < keys.size()) {
                    apiKeyDAO.delete(keys.get(row).id());
                    auditService.log(currentUser, "DELETE_API_KEY", "SYSTEM", null,
                            "Key: " + keys.get(row).name());
                }
                refreshTable.run();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Gagal mencabut key:\n" + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        JLabel hint = new JLabel("<html><i>Sertakan key di header: <b>Authorization: Bearer {key}</b></i></html>");
        hint.setFont(UITheme.FONT_SMALL);
        hint.setForeground(UITheme.TEXT_SECONDARY);

        JPanel formRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        formRow.setOpaque(false);
        formRow.add(new JLabel("Nama Key:"));
        formRow.add(keyNameField);
        formRow.add(generateBtn);
        formRow.add(revokeBtn);

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        body.add(tableScroll);
        body.add(Box.createVerticalStrut(10));
        body.add(formRow);
        body.add(Box.createVerticalStrut(6));
        body.add(hint);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private void updateApiStatus() {
        if (apiServer.isRunning()) {
            apiStatusLabel.setText(I18n.get("settings.api_status", "AKTIF", String.valueOf(apiServer.getPort())));
            apiStatusLabel.setForeground(UITheme.SUCCESS);
        } else {
            apiStatusLabel.setText(I18n.get("settings.api_status", "TIDAK AKTIF", "-"));
            apiStatusLabel.setForeground(UITheme.DANGER);
        }
    }

    // ── Email Notification Config ─────────────────────────────────────────
    private JPanel buildEmailNotificationCard() {
        JPanel card = createCardShell("📧 Notifikasi Email",
                "Konfigurasi SMTP untuk notifikasi laporan kritis via email");
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 300));

        // Load existing env/config values as hints
        JTextField smtpHostField   = new JTextField(getEnvOrProp("SMTP_HOST", "smtp.gmail.com"), 20);
        JTextField smtpPortField   = new JTextField(getEnvOrProp("SMTP_PORT", "587"), 6);
        JTextField smtpUserField   = new JTextField(getEnvOrProp("SMTP_USERNAME", ""), 20);
        JPasswordField smtpPassField = new JPasswordField(getEnvOrProp("SMTP_PASSWORD", ""), 20);
        JTextField recipientsField = new JTextField(getEnvOrProp("NOTIFICATION_EMAILS", ""), 28);
        UITheme.styleTextField(smtpHostField);
        UITheme.styleTextField(smtpPortField);
        UITheme.styleTextField(smtpUserField);
        UITheme.stylePasswordField(smtpPassField);
        UITheme.styleTextField(recipientsField);
        recipientsField.setToolTipText("Pisahkan beberapa email dengan koma");

        boolean emailEnabled = !getEnvOrProp("SMTP_USERNAME", "").isEmpty();
        JLabel statusLbl = new JLabel(emailEnabled
                ? "Status: ✓ Aktif (" + getEnvOrProp("SMTP_USERNAME","") + ")"
                : "Status: Belum dikonfigurasi");
        statusLbl.setFont(UITheme.FONT_SMALL);
        statusLbl.setForeground(emailEnabled ? UITheme.SUCCESS : UITheme.WARNING);

        JPanel form = new JPanel(new GridLayout(5, 2, 8, 6));
        form.setOpaque(false);
        form.add(fieldLabel("SMTP Host:")); form.add(smtpHostField);
        form.add(fieldLabel("SMTP Port:")); form.add(smtpPortField);
        form.add(fieldLabel("Username:")); form.add(smtpUserField);
        form.add(fieldLabel("Password:")); form.add(smtpPassField);
        form.add(fieldLabel("Penerima (pisah koma):")); form.add(recipientsField);

        JButton saveBtn = UITheme.createPrimaryButton("Simpan & Aktifkan");
        saveBtn.setPreferredSize(new Dimension(160, 36));
        saveBtn.addActionListener(e -> {
            String host = smtpHostField.getText().trim();
            String port = smtpPortField.getText().trim();
            String user = smtpUserField.getText().trim();
            String pass = new String(smtpPassField.getPassword()).trim();
            String recip = recipientsField.getText().trim();
            if (host.isEmpty() || user.isEmpty() || recip.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Host, username, dan penerima wajib diisi.",
                        "Input Tidak Lengkap", JOptionPane.WARNING_MESSAGE);
                return;
            }
            // Simpan ke system properties agar EmailNotificationService bisa membaca
            // (berlaku untuk sesi ini; persisten via properties file di user.home)
            saveNotificationConfig("email", host, port, user, pass, recip);
            statusLbl.setText("Status: ✓ Aktif (" + user + ")");
            statusLbl.setForeground(UITheme.SUCCESS);
            auditService.log(currentUser, "SETTING_EMAIL", "SYSTEM", null, "Email notifikasi dikonfigurasi");
            JOptionPane.showMessageDialog(this, "Konfigurasi email berhasil disimpan.",
                    "Berhasil", JOptionPane.INFORMATION_MESSAGE);
        });

        JLabel hint = new JLabel("<html><i>Tip Gmail: gunakan App Password, bukan password biasa. " +
                "Aktifkan 2FA lalu buat App Password di myaccount.google.com</i></html>");
        hint.setFont(UITheme.FONT_SMALL);
        hint.setForeground(UITheme.TEXT_SECONDARY);

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        body.add(statusLbl);
        body.add(Box.createVerticalStrut(10));
        body.add(form);
        body.add(Box.createVerticalStrut(8));
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        btnRow.setOpaque(false);
        btnRow.add(saveBtn);
        body.add(btnRow);
        body.add(Box.createVerticalStrut(6));
        body.add(hint);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    // ── Telegram Notification Config ──────────────────────────────────────
    private JPanel buildTelegramNotificationCard() {
        JPanel card = createCardShell("✈️ Notifikasi Telegram",
                "Kirim alert laporan kritis ke Telegram bot/group Anda");
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 220));

        JTextField tokenField  = new JTextField(getEnvOrProp("TELEGRAM_BOT_TOKEN", ""), 30);
        JTextField chatIdField = new JTextField(getEnvOrProp("TELEGRAM_CHAT_ID", ""), 20);
        UITheme.styleTextField(tokenField);
        UITheme.styleTextField(chatIdField);
        tokenField.setToolTipText("Dapatkan dari @BotFather di Telegram");
        chatIdField.setToolTipText("Chat ID bisa berupa angka atau @username_grup");

        boolean tgEnabled = !getEnvOrProp("TELEGRAM_BOT_TOKEN", "").isEmpty();
        JLabel statusLbl = new JLabel(tgEnabled
                ? "Status: ✓ Aktif" : "Status: Belum dikonfigurasi");
        statusLbl.setFont(UITheme.FONT_SMALL);
        statusLbl.setForeground(tgEnabled ? UITheme.SUCCESS : UITheme.WARNING);

        JPanel form = new JPanel(new GridLayout(2, 2, 8, 6));
        form.setOpaque(false);
        form.add(fieldLabel("Bot Token:")); form.add(tokenField);
        form.add(fieldLabel("Chat ID:")); form.add(chatIdField);

        JButton saveBtn = UITheme.createPrimaryButton("Simpan & Aktifkan");
        saveBtn.setPreferredSize(new Dimension(160, 36));

        JButton testBtn = UITheme.createSecondaryButton("Test Kirim");
        testBtn.setPreferredSize(new Dimension(110, 36));
        testBtn.setToolTipText("Kirim pesan test ke Telegram untuk verifikasi koneksi");

        saveBtn.addActionListener(e -> {
            String token = tokenField.getText().trim();
            String chatId = chatIdField.getText().trim();
            if (token.isEmpty() || chatId.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Bot Token dan Chat ID wajib diisi.",
                        "Input Tidak Lengkap", JOptionPane.WARNING_MESSAGE);
                return;
            }
            saveNotificationConfig("telegram", token, chatId, "", "", "");
            statusLbl.setText("Status: ✓ Aktif");
            statusLbl.setForeground(UITheme.SUCCESS);
            auditService.log(currentUser, "SETTING_TELEGRAM", "SYSTEM", null, "Telegram notifikasi dikonfigurasi");
            JOptionPane.showMessageDialog(this, "Konfigurasi Telegram berhasil disimpan.",
                    "Berhasil", JOptionPane.INFORMATION_MESSAGE);
        });

        testBtn.addActionListener(e -> {
            String token = tokenField.getText().trim();
            String chatId = chatIdField.getText().trim();
            if (token.isEmpty() || chatId.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Isi Bot Token dan Chat ID terlebih dahulu.",
                        "Input Kosong", JOptionPane.WARNING_MESSAGE);
                return;
            }
            testBtn.setEnabled(false);
            testBtn.setText("Mengirim...");
            // Kirim di background thread
            new Thread(() -> {
                com.firesentry.service.TelegramNotificationService svc =
                        new com.firesentry.service.TelegramNotificationService();
                boolean ok = svc.sendSync(token, chatId,
                        "✅ *Test dari Fire Sentry*\n\nKonfigurasi Telegram berhasil\\! " +
                        "Notifikasi laporan kebakaran akan dikirim ke sini secara realtime\\.");
                SwingUtilities.invokeLater(() -> {
                    testBtn.setEnabled(true);
                    testBtn.setText("Test Kirim");
                    if (ok) {
                        JOptionPane.showMessageDialog(this,
                                "Berhasil! Cek pesan masuk di Telegram kamu.",
                                "Test Berhasil ✓", JOptionPane.INFORMATION_MESSAGE);
                    } else {
                        JOptionPane.showMessageDialog(this,
                                "Gagal mengirim pesan.\n\n" +
                                "Periksa:\n" +
                                "• Bot Token benar?\n" +
                                "• Chat ID benar?\n" +
                                "• Bot sudah di-Start atau sudah masuk grup?\n" +
                                "• Koneksi internet aktif?",
                                "Test Gagal", JOptionPane.ERROR_MESSAGE);
                    }
                });
            }, "telegram-test").start();
        });

        JLabel hint = new JLabel("<html><i>Buat bot di @BotFather → salin token → tambahkan bot ke grup → " +
                "dapatkan Chat ID via api.telegram.org/bot{token}/getUpdates</i></html>");
        hint.setFont(UITheme.FONT_SMALL);
        hint.setForeground(UITheme.TEXT_SECONDARY);

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        body.add(statusLbl);
        body.add(Box.createVerticalStrut(10));
        body.add(form);
        body.add(Box.createVerticalStrut(8));
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btnRow.setOpaque(false);
        btnRow.add(saveBtn);
        btnRow.add(testBtn);
        body.add(btnRow);
        body.add(Box.createVerticalStrut(6));
        body.add(hint);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    /**
     * Simpan konfigurasi notifikasi ke file .properties di user home,
     * sekaligus set sebagai System property agar service yang sedang berjalan
     * dapat membaca nilai baru (tanpa restart aplikasi).
     */
    private void saveNotificationConfig(String type, String a, String b, String c, String d, String e) {
        java.util.Properties p = new java.util.Properties();
        java.io.File f = new java.io.File(
                System.getProperty("user.home") + java.io.File.separator +
                ".fire-sentry" + java.io.File.separator + "notifications.properties");
        // Load existing
        if (f.exists()) {
            try (java.io.InputStream in = new java.io.FileInputStream(f)) { p.load(in); }
            catch (Exception ex) { /* ignore */ }
        }
        if ("email".equals(type)) {
            p.setProperty("SMTP_HOST", a);
            p.setProperty("SMTP_PORT", b);
            p.setProperty("SMTP_USERNAME", c);
            p.setProperty("SMTP_PASSWORD", d);
            p.setProperty("NOTIFICATION_EMAILS", e);
            System.setProperty("SMTP_HOST", a);
            System.setProperty("SMTP_PORT", b);
            System.setProperty("SMTP_USERNAME", c);
            System.setProperty("SMTP_PASSWORD", d);
            System.setProperty("NOTIFICATION_EMAILS", e);
        } else if ("telegram".equals(type)) {
            p.setProperty("TELEGRAM_BOT_TOKEN", a);
            p.setProperty("TELEGRAM_CHAT_ID", b);
            System.setProperty("TELEGRAM_BOT_TOKEN", a);
            System.setProperty("TELEGRAM_CHAT_ID", b);
        }
        try {
            f.getParentFile().mkdirs();
            try (java.io.OutputStream out = new java.io.FileOutputStream(f)) {
                p.store(out, "Fire Sentry — Notification Configuration");
            }
        } catch (Exception ex) {
            // non-fatal
        }
    }

    /**
     * Baca nilai dari: System env → System property → default.
     * Memungkinkan konfigurasi yang disimpan via saveNotificationConfig()
     * terbaca walau tidak di-restart.
     */
    private String getEnvOrProp(String key, String def) {
        String env = System.getenv(key);
        if (env != null && !env.isEmpty()) return env;
        String prop = System.getProperty(key);
        if (prop != null && !prop.isEmpty()) return prop;
        return def;
    }
}
