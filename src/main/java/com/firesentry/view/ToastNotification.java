package com.firesentry.view;

import com.firesentry.view.theme.UITheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/**
 * Toast notification ringan yang muncul di pojok kanan bawah layar
 * dan menghilang otomatis tanpa memblokir interaksi user.
 *
 * Digunakan untuk notifikasi non-kritis (laporan baru, info, sukses).
 * Untuk laporan risiko SANGAT TINGGI yang membutuhkan perhatian segera,
 * tetap gunakan dialog biasa.
 */
public class ToastNotification extends JWindow {

    public enum Type { INFO, SUCCESS, WARNING, DANGER }

    private static final int TOAST_WIDTH  = 360;
    private static final int TOAST_HEIGHT = 80;
    private static final int PADDING      = 18;
    private static final int CORNER_ARC   = 14;
    private static final int DISPLAY_MS   = 4000;
    private static final int FADE_MS      = 300;
    private static final int FADE_STEPS   = 15;

    private float opacity = 0f;

    private ToastNotification(Window parent, String title, String message, Type type) {
        super(parent);
        setSize(TOAST_WIDTH, TOAST_HEIGHT);
        setOpacity(0f);

        // Posisi: pojok kanan bawah layar
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        setLocation(screen.width - TOAST_WIDTH - 24, screen.height - TOAST_HEIGHT - 60);

        Color bg;
        Color icon;
        String iconText;
        switch (type) {
            case SUCCESS -> { bg = new Color(27, 94, 32); icon = new Color(200, 255, 200); iconText = "✓"; }
            case WARNING -> { bg = new Color(230, 81, 0); icon = new Color(255, 230, 180); iconText = "⚠"; }
            case DANGER  -> { bg = new Color(183, 28, 28); icon = new Color(255, 200, 200); iconText = "🔥"; }
            default      -> { bg = new Color(33, 33, 33); icon = new Color(220, 220, 220); iconText = "ℹ"; }
        }

        JPanel content = new JPanel(new BorderLayout(12, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bg);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), CORNER_ARC, CORNER_ARC));
                g2.dispose();
            }
        };
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(PADDING, PADDING, PADDING, PADDING));

        // Icon
        JLabel iconLbl = new JLabel(iconText);
        iconLbl.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 22));
        iconLbl.setForeground(icon);
        iconLbl.setVerticalAlignment(SwingConstants.CENTER);

        // Text
        JPanel textPanel = new JPanel();
        textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
        textPanel.setOpaque(false);

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 13));
        titleLbl.setForeground(Color.WHITE);

        JLabel msgLbl = new JLabel("<html>" + message + "</html>");
        msgLbl.setFont(new Font(UITheme.getUiFontName(), Font.PLAIN, 11));
        msgLbl.setForeground(new Color(220, 220, 220));

        textPanel.add(titleLbl);
        textPanel.add(Box.createVerticalStrut(3));
        textPanel.add(msgLbl);

        content.add(iconLbl, BorderLayout.WEST);
        content.add(textPanel, BorderLayout.CENTER);

        // Klik untuk tutup
        content.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                dispose();
            }
        });
        content.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        setContentPane(content);
    }

    /**
     * Tampilkan toast notification.
     *
     * @param parent  window induk (untuk posisi referensi)
     * @param title   judul singkat
     * @param message pesan detail
     * @param type    tipe (INFO, SUCCESS, WARNING, DANGER)
     */
    public static void show(Window parent, String title, String message, Type type) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> show(parent, title, message, type));
            return;
        }
        ToastNotification toast = new ToastNotification(parent, title, message, type);
        toast.setVisible(true);
        toast.fadeIn();
    }

    /** Versi tanpa parent window (pakai screen center sebagai referensi). */
    public static void show(String title, String message, Type type) {
        show(null, title, message, type);
    }

    private void fadeIn() {
        Timer fadeTimer = new Timer(FADE_MS / FADE_STEPS, null);
        fadeTimer.addActionListener(e -> {
            opacity += 1f / FADE_STEPS;
            if (opacity >= 1f) {
                opacity = 1f;
                fadeTimer.stop();
                // Schedule auto-dismiss after display time
                Timer dismissTimer = new Timer(DISPLAY_MS, ev -> fadeOut());
                dismissTimer.setRepeats(false);
                dismissTimer.start();
            }
            try { setOpacity(opacity); } catch (Exception ignored) { }
        });
        fadeTimer.start();
    }

    private void fadeOut() {
        Timer fadeTimer = new Timer(FADE_MS / FADE_STEPS, null);
        fadeTimer.addActionListener(e -> {
            opacity -= 1f / FADE_STEPS;
            if (opacity <= 0f) {
                fadeTimer.stop();
                dispose();
                return;
            }
            try { setOpacity(opacity); } catch (Exception ignored) { }
        });
        fadeTimer.start();
    }
}
