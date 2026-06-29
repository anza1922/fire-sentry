package com.firesentry.view.theme;

import javax.swing.*;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;

/**
 * Tema visual konsisten untuk seluruh aplikasi Fire Sentry.
 */
public final class UITheme {

    // ── Brand colors (tidak berubah antara tema) ──────────────────────────
    public static final Color PRIMARY        = new Color(183, 28, 28);
    public static final Color PRIMARY_DARK   = new Color(136, 14, 14);
    public static final Color PRIMARY_LIGHT  = new Color(239, 83, 80);
    public static final Color ACCENT         = new Color(255, 111, 0);
    public static final Color SUCCESS        = new Color(46, 125, 50);
    public static final Color WARNING        = new Color(245, 124, 0);
    public static final Color DANGER         = new Color(198, 40, 40);
    public static final Color TEXT_ON_PRIMARY = Color.WHITE;
    public static final Color SIDEBAR_ACTIVE = new Color(183, 28, 28);

    // ── Dark mode state ───────────────────────────────────────────────────
    private static boolean darkMode = false;

    // ── Palette light ─────────────────────────────────────────────────────
    private static final Color LIGHT_BACKGROUND     = new Color(244, 246, 249);
    private static final Color LIGHT_SURFACE        = Color.WHITE;
    private static final Color LIGHT_SIDEBAR        = new Color(38, 42, 51);
    private static final Color LIGHT_SIDEBAR_HOVER  = new Color(55, 60, 72);
    private static final Color LIGHT_TEXT_PRIMARY   = new Color(33, 37, 41);
    private static final Color LIGHT_TEXT_SECONDARY = new Color(108, 117, 125);
    private static final Color LIGHT_BORDER         = new Color(222, 226, 230);

    // ── Palette dark ──────────────────────────────────────────────────────
    private static final Color DARK_BACKGROUND     = new Color(18, 18, 18);
    private static final Color DARK_SURFACE        = new Color(30, 30, 30);
    private static final Color DARK_SIDEBAR        = new Color(15, 15, 15);
    private static final Color DARK_SIDEBAR_HOVER  = new Color(40, 40, 40);
    private static final Color DARK_TEXT_PRIMARY   = new Color(230, 230, 230);
    private static final Color DARK_TEXT_SECONDARY = new Color(150, 150, 155);
    private static final Color DARK_BORDER         = new Color(55, 55, 60);

    // ── Dynamic color accessors ───────────────────────────────────────────
    // Diakses lewat nama field agar kompatibel dengan kode lama yang pakai UITheme.BACKGROUND dll.
    // Karena Java tidak bisa punya non-final static field yang computed, kita expose via method
    // dan juga field yang di-update saat toggleDarkMode().

    public static Color BACKGROUND     = LIGHT_BACKGROUND;
    public static Color SURFACE        = LIGHT_SURFACE;
    public static Color SIDEBAR        = LIGHT_SIDEBAR;
    public static Color SIDEBAR_HOVER  = LIGHT_SIDEBAR_HOVER;
    public static Color TEXT_PRIMARY   = LIGHT_TEXT_PRIMARY;
    public static Color TEXT_SECONDARY = LIGHT_TEXT_SECONDARY;
    public static Color BORDER         = LIGHT_BORDER;

    /**
     * Toggle dark/light mode. Memperbarui semua warna dinamis dan
     * menerapkan ulang UIManager defaults.
     * Caller harus memanggil SwingUtilities.updateComponentTreeUI(rootFrame)
     * setelah ini untuk refresh visual.
     */
    public static void setDarkMode(boolean dark) {
        darkMode = dark;
        if (dark) {
            BACKGROUND     = DARK_BACKGROUND;
            SURFACE        = DARK_SURFACE;
            SIDEBAR        = DARK_SIDEBAR;
            SIDEBAR_HOVER  = DARK_SIDEBAR_HOVER;
            TEXT_PRIMARY   = DARK_TEXT_PRIMARY;
            TEXT_SECONDARY = DARK_TEXT_SECONDARY;
            BORDER         = DARK_BORDER;
        } else {
            BACKGROUND     = LIGHT_BACKGROUND;
            SURFACE        = LIGHT_SURFACE;
            SIDEBAR        = LIGHT_SIDEBAR;
            SIDEBAR_HOVER  = LIGHT_SIDEBAR_HOVER;
            TEXT_PRIMARY   = LIGHT_TEXT_PRIMARY;
            TEXT_SECONDARY = LIGHT_TEXT_SECONDARY;
            BORDER         = LIGHT_BORDER;
        }
        applyGlobalTheme();
    }

    public static boolean isDarkMode() { return darkMode; }

    public static final Font FONT_TITLE = new Font(getUiFontName(), Font.BOLD, 22);
    public static final Font FONT_HEADING = new Font(getUiFontName(), Font.BOLD, 18);
    public static final Font FONT_SUBHEADING = new Font(getUiFontName(), Font.PLAIN, 13);
    public static final Font FONT_BODY = new Font(getUiFontName(), Font.PLAIN, 13);
    public static final Font FONT_SMALL = new Font(getUiFontName(), Font.PLAIN, 11);
    public static final Font FONT_BUTTON = new Font(getUiFontName(), Font.BOLD, 13);

    private UITheme() {
    }

    public static void applyGlobalTheme() {
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("OptionPane.background", BACKGROUND);
        UIManager.put("TextField.background", SURFACE);
        UIManager.put("TextField.foreground", TEXT_PRIMARY);
        UIManager.put("TextField.font", FONT_BODY);
        UIManager.put("PasswordField.background", SURFACE);
        UIManager.put("PasswordField.foreground", TEXT_PRIMARY);
        UIManager.put("PasswordField.font", FONT_BODY);
        UIManager.put("ComboBox.background", SURFACE);
        UIManager.put("ComboBox.foreground", TEXT_PRIMARY);
        UIManager.put("ComboBox.font", FONT_BODY);
        UIManager.put("TextArea.background", SURFACE);
        UIManager.put("TextArea.foreground", TEXT_PRIMARY);
        UIManager.put("TextArea.font", FONT_BODY);
        UIManager.put("Label.foreground", TEXT_PRIMARY);
        UIManager.put("Label.font", FONT_BODY);
        UIManager.put("ScrollPane.background", SURFACE);
        UIManager.put("Table.background", SURFACE);
        UIManager.put("Table.foreground", TEXT_PRIMARY);
        UIManager.put("Table.font", FONT_BODY);
        UIManager.put("Table.gridColor", BORDER);
        UIManager.put("Table.selectionBackground", new Color(255, 235, 238));
        UIManager.put("Table.selectionForeground", TEXT_PRIMARY);
        UIManager.put("Button.background", SURFACE);
        UIManager.put("Button.foreground", TEXT_PRIMARY);
        UIManager.put("Button.font", FONT_BODY);
        UIManager.put("Button.focus", new Color(0, 0, 0, 0));
    }

    public static String getUiFontName() {
        String[] preferred = {"Segoe UI", "Inter", "Roboto", "SansSerif"};
        GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
        String[] available = ge.getAvailableFontFamilyNames();
        for (String font : preferred) {
            for (String name : available) {
                if (name.equalsIgnoreCase(font)) {
                    return name;
                }
            }
        }
        return "SansSerif";
    }

    public static Border cardBorder() {
        return new CompoundBorder(
                new LineBorder(BORDER, 1, true),
                new EmptyBorder(16, 16, 16, 16)
        );
    }

    public static Border inputBorder() {
        return new CompoundBorder(
                new LineBorder(BORDER, 1, true),
                new EmptyBorder(8, 10, 8, 10)
        );
    }

    public static void styleTextField(JTextField field) {
        field.setFont(FONT_BODY);
        field.setBorder(inputBorder());
        field.setBackground(SURFACE);
    }

    public static void stylePasswordField(JPasswordField field) {
        field.setFont(FONT_BODY);
        field.setBorder(inputBorder());
        field.setBackground(SURFACE);
    }

    public static void styleComboBox(JComboBox<?> combo) {
        combo.setFont(FONT_BODY);
        combo.setBackground(SURFACE);
    }

    public static void styleTextArea(JTextArea area) {
        area.setFont(FONT_BODY);
        area.setBorder(new EmptyBorder(8, 10, 8, 10));
        area.setBackground(SURFACE);
    }

    public static JButton createPrimaryButton(String text) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = getModel().isRollover() ? PRIMARY_LIGHT : PRIMARY;
                if (!isEnabled()) {
                    bg = new Color(200, 200, 200);
                } else if (getModel().isPressed()) {
                    bg = PRIMARY_DARK;
                }
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.setColor(TEXT_ON_PRIMARY);
                g2.setFont(FONT_BUTTON);
                FontMetrics fm = g2.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(getText(), x, y);
                g2.dispose();
            }
        };
        button.setFont(FONT_BUTTON);
        button.setForeground(TEXT_ON_PRIMARY);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setUI(new BasicButtonUI());
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setPreferredSize(new Dimension(160, 40));
        return button;
    }

    public static JButton createSecondaryButton(String text) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                Color bg = SURFACE;
                if (getModel().isRollover()) {
                    bg = new Color(248, 249, 250);
                }
                if (getModel().isPressed()) {
                    bg = new Color(233, 236, 239);
                }
                if (!isEnabled()) {
                    bg = new Color(245, 245, 245);
                }

                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.setColor(BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);

                g2.setColor(isEnabled() ? TEXT_PRIMARY : TEXT_SECONDARY);
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(getText(), x, y);
                g2.dispose();
            }
        };
        button.setFont(FONT_BODY);
        button.setForeground(TEXT_PRIMARY);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setUI(new BasicButtonUI());
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(new EmptyBorder(8, 16, 8, 16));
        return button;
    }

    public static JButton createHeaderButton(String text) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                Color bg = new Color(255, 255, 255, 35);
                if (getModel().isRollover()) {
                    bg = new Color(255, 255, 255, 70);
                }
                if (getModel().isPressed()) {
                    bg = new Color(255, 255, 255, 100);
                }

                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.setColor(new Color(255, 255, 255, 180));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);

                g2.setColor(TEXT_ON_PRIMARY);
                g2.setFont(new Font(getUiFontName(), Font.BOLD, 12));
                FontMetrics fm = g2.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(getText(), x, y);
                g2.dispose();
            }
        };
        button.setFont(new Font(getUiFontName(), Font.BOLD, 12));
        button.setForeground(TEXT_ON_PRIMARY);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setUI(new BasicButtonUI());
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setPreferredSize(new Dimension(90, 34));
        button.setBorder(new EmptyBorder(6, 14, 6, 14));
        return button;
    }

    public static JButton createSidebarButton(String label) {
        JButton button = new JButton(label) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                Color bg = getBackground();
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);

                if (Boolean.TRUE.equals(getClientProperty("sidebar.active"))) {
                    g2.setColor(new Color(255, 255, 255, 40));
                    g2.fillRoundRect(0, 0, 4, getHeight(), 4, 4);
                }

                g2.setColor(getForeground());
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                int x = 18;
                int y = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(getText(), x, y);
                g2.dispose();
            }
        };
        button.putClientProperty("sidebar.active", false);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        button.setPreferredSize(new Dimension(200, 44));
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setFont(FONT_BODY);
        button.setForeground(new Color(230, 230, 230));
        button.setBackground(SIDEBAR);
        button.setBorder(new EmptyBorder(10, 12, 10, 12));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setUI(new BasicButtonUI());
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    public static void setSidebarButtonActive(JButton button, boolean active) {
        button.putClientProperty("sidebar.active", active);
        button.setBackground(active ? SIDEBAR_ACTIVE : SIDEBAR);
        button.setForeground(active ? TEXT_ON_PRIMARY : new Color(230, 230, 230));
        Font font = active ? new Font(getUiFontName(), Font.BOLD, 13) : FONT_BODY;
        button.setFont(font);
        button.repaint();
    }
    public static void styleTable(JTable table) {
        table.setRowHeight(32);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setBackground(new Color(248, 249, 250));
        header.setForeground(TEXT_SECONDARY);
        header.setFont(new Font(getUiFontName(), Font.BOLD, 12));
        header.setBorder(new MatteBorder(0, 0, 2, 0, BORDER));
        // Fix: pakai setPreferredSize dengan lebar 0 (auto) bukan getWidth() yang selalu 0
        header.setPreferredSize(new Dimension(0, 36));
    }

    public static JPanel createPageHeader(String title, String subtitle) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(0, 0, 12, 0));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(FONT_HEADING);
        titleLabel.setForeground(TEXT_PRIMARY);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitleLabel = new JLabel(subtitle);
        subtitleLabel.setFont(FONT_SUBHEADING);
        subtitleLabel.setForeground(TEXT_SECONDARY);
        subtitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        panel.add(titleLabel);
        panel.add(Box.createVerticalStrut(4));
        panel.add(subtitleLabel);
        return panel;
    }

    public static JPanel createStatCard(String label, String value, Color accentColor) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(SURFACE);
        card.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 0, 4, accentColor),
                new CompoundBorder(
                        new LineBorder(BORDER, 1, true),
                        new EmptyBorder(14, 16, 14, 16)
                )
        ));

        JLabel valueLabel = new JLabel(value);
        valueLabel.setFont(new Font(getUiFontName(), Font.BOLD, 24));
        valueLabel.setForeground(TEXT_PRIMARY);

        JLabel descLabel = new JLabel(label);
        descLabel.setFont(FONT_SMALL);
        descLabel.setForeground(TEXT_SECONDARY);

        card.add(valueLabel, BorderLayout.NORTH);
        card.add(descLabel, BorderLayout.CENTER);
        return card;
    }

    public static DefaultTableCellRenderer createRiskLevelRenderer() {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(SwingConstants.CENTER);
                if (value == null) {
                    return this;
                }
                String level = value.toString().toUpperCase();
                Color bg;
                Color fg = TEXT_ON_PRIMARY;
                switch (level) {
                    case "RENDAH" -> bg = SUCCESS;
                    case "SEDANG" -> bg = WARNING;
                    case "TINGGI" -> bg = ACCENT;
                    case "SANGAT TINGGI" -> bg = DANGER;
                    default -> {
                        bg = TEXT_SECONDARY;
                        fg = TEXT_ON_PRIMARY;
                    }
                }
                if (isSelected) {
                    setBackground(bg.darker());
                } else {
                    setBackground(bg);
                }
                setForeground(fg);
                setFont(new Font(getUiFontName(), Font.BOLD, 11));
                setBorder(new EmptyBorder(4, 8, 4, 8));
                setOpaque(true);
                return this;
            }
        };
    }

    public static DefaultTableCellRenderer createStatusRenderer() {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(SwingConstants.CENTER);
                if (value == null) {
                    return this;
                }
                String status = value.toString().toUpperCase();
                Color fg;
                switch (status) {
                    case "BARU" -> fg = isSelected ? TEXT_PRIMARY : ACCENT;
                    case "DIPROSES" -> fg = isSelected ? TEXT_PRIMARY : WARNING;
                    case "SELESAI" -> fg = isSelected ? TEXT_PRIMARY : SUCCESS;
                    default -> fg = isSelected ? TEXT_PRIMARY : TEXT_SECONDARY;
                }
                setForeground(fg);
                setFont(new Font(getUiFontName(), Font.BOLD, 12));
                return this;
            }
        };
    }

    private static Image appIcon;

    /**
     * Membuat icon logo Fire Sentry berupa badge/shield dengan api, menara pengawas,
     * dan teks "FIRE SENTRY" — menyerupai desain logo resmi.
     */
    public static ImageIcon createFireIcon(int size) {
        // Render pada resolusi 4x untuk kualitas tinggi, lalu scale down
        int render = Math.max(size * 4, 256);
        BufferedImage img = new BufferedImage(render, render, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        float sc = render / 256f; // scale factor relative to 256px design

        // ── Badge / Shield shape ──────────────────────────────────────────────
        // Hexagonal badge dengan lekukan bawah menunjuk ke tengah
        int[] bx = {
            r(sc, 128), r(sc, 230), r(sc, 245), r(sc, 230),
            r(sc, 128), r(sc, 26),  r(sc, 11),  r(sc, 26)
        };
        int[] by = {
            r(sc,  10), r(sc,  42), r(sc, 130), r(sc, 200),
            r(sc, 246), r(sc, 200), r(sc, 130), r(sc,  42)
        };

        // Badge outer border (merah terang)
        g.setColor(new Color(220, 30, 30));
        g.setStroke(new BasicStroke(sc * 9, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawPolygon(bx, by, 8);

        // Badge fill (hitam gelap / near-black)
        g.setColor(new Color(18, 18, 18));
        g.fillPolygon(bx, by, 8);

        // Inner border line (merah lebih muda)
        g.setColor(new Color(255, 60, 60, 180));
        g.setStroke(new BasicStroke(sc * 3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawPolygon(bx, by, 8);

        // ── Silhouette pohon (latar) ──────────────────────────────────────────
        g.setColor(new Color(35, 35, 35));
        // Pohon kiri
        drawPineTree(g, sc, 52, 155, 28, 60);
        drawPineTree(g, sc, 34, 165, 20, 45);
        // Pohon kanan
        drawPineTree(g, sc, 204, 155, 28, 60);
        drawPineTree(g, sc, 222, 165, 20, 45);

        // ── Nyala api utama (di belakang menara) ─────────────────────────────
        // Layer terluar — merah tua
        drawFlame(g, sc, 128, 155, 80, 110, new Color(180, 20, 0, 220));
        // Layer tengah — oranye
        drawFlame(g, sc, 128, 155, 58, 90,  new Color(255, 100, 0));
        // Layer atas — oranye-kuning
        drawFlame(g, sc, 128, 148, 42, 70,  new Color(255, 165, 0));
        // Inti api — kuning
        drawFlame(g, sc, 128, 142, 26, 50,  new Color(255, 220, 40));
        // Titik inti — putih-kuning
        g.setColor(new Color(255, 255, 180, 200));
        int gx = r(sc, 118); int gy = r(sc, 108);
        int gs = r(sc, 20);
        g.fillOval(gx, gy, gs, gs);

        // ── Menara pengawas api ───────────────────────────────────────────────
        drawWatchTower(g, sc);

        // ── Label text area (background banner) ──────────────────────────────
        // Area banner merah di bawah
        int[] banX = {r(sc,22), r(sc,234), r(sc,234), r(sc,22)};
        int[] banY = {r(sc,168), r(sc,168), r(sc,220), r(sc,220)};
        g.setColor(new Color(15, 15, 15, 230));
        g.fillPolygon(banX, banY, 4);

        // Garis tepi banner atas
        g.setColor(new Color(200, 20, 20));
        g.setStroke(new BasicStroke(sc * 2.5f));
        g.drawLine(r(sc, 22), r(sc, 168), r(sc, 234), r(sc, 168));

        // ── Teks "FIRE" ───────────────────────────────────────────────────────
        int fireSize = r(sc, 36);
        Font fireFont = new Font("Arial Black", Font.BOLD, fireSize);
        if (fireFont.getFamily().equals("Dialog")) {
            fireFont = new Font("SansSerif", Font.BOLD, fireSize);
        }
        g.setFont(fireFont);

        // Stroke putih untuk teks FIRE
        g.setColor(new Color(60, 60, 60));
        g.setStroke(new BasicStroke(sc * 5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        FontRenderContext frc = g.getFontRenderContext();
        Rectangle2D fireBounds = fireFont.getStringBounds("FIRE", frc);
        int fireX = (int)((render - fireBounds.getWidth()) / 2);
        int fireY = r(sc, 196);

        // Gambar outline teks FIRE
        GlyphVector gvFire = fireFont.createGlyphVector(frc, "FIRE");
        java.awt.Shape fireShape = gvFire.getOutline(fireX, fireY);
        g.draw(fireShape);
        // Fill gradient putih → abu
        g.setPaint(new GradientPaint(0, fireY - fireSize, Color.WHITE, 0, fireY + 4, new Color(200, 200, 200)));
        g.fill(fireShape);

        // ── Teks "SENTRY" ─────────────────────────────────────────────────────
        int sentrySize = r(sc, 24);
        Font sentryFont = new Font("Arial Black", Font.BOLD, sentrySize);
        if (sentryFont.getFamily().equals("Dialog")) {
            sentryFont = new Font("SansSerif", Font.BOLD, sentrySize);
        }
        g.setFont(sentryFont);
        Rectangle2D sentryBounds = sentryFont.getStringBounds("SENTRY", frc);
        int sentryX = (int)((render - sentryBounds.getWidth()) / 2);
        int sentryY = r(sc, 218);

        GlyphVector gvSentry = sentryFont.createGlyphVector(frc, "SENTRY");
        java.awt.Shape sentryShape = gvSentry.getOutline(sentryX, sentryY);
        g.setColor(new Color(60, 0, 0));
        g.setStroke(new BasicStroke(sc * 5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(sentryShape);
        g.setColor(new Color(220, 30, 30));
        g.fill(sentryShape);

        // ── Mini shield + flame di bawah ─────────────────────────────────────
        drawMiniShield(g, sc, 128, 240);

        g.dispose();

        // Scale down ke ukuran target
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gs2 = out.createGraphics();
        gs2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        gs2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        gs2.drawImage(img, 0, 0, size, size, null);
        gs2.dispose();
        return new ImageIcon(out);
    }

    /** Konversi koordinat design-space (0-256) ke render-space. */
    private static int r(float sc, int v) { return Math.round(sc * v); }

    /** Gambar pohon pinus sederhana di koordinat (cx, base). */
    private static void drawPineTree(Graphics2D g, float sc, int cx, int base, int w, int h) {
        // 3 lapis segitiga
        for (int i = 0; i < 3; i++) {
            float t = i / 3f;
            int ty = r(sc, base - (int)(h * (1 - t * 0.4f)));
            int by2 = r(sc, base - (int)(h * t * 0.5f));
            int tw = r(sc, (int)(w * (0.4f + t * 0.6f)));
            int[] px = {r(sc, cx), r(sc, cx) - tw, r(sc, cx) + tw};
            int[] py = {ty, by2, by2};
            g.fillPolygon(px, py, 3);
        }
        // Batang
        g.fillRect(r(sc, cx) - r(sc, 3), r(sc, base - (int)(h * 0.15f)), r(sc, 6), r(sc, (int)(h * 0.18f)));
    }

    /** Gambar lidah api berbentuk teardrop. */
    private static void drawFlame(Graphics2D g, float sc, int cx, int baseY, int w, int h, Color c) {
        g.setColor(c);
        // Menggunakan cubic bezier via Path2D
        Path2D path = new Path2D.Float();
        int bx = r(sc, cx);
        int by2 = r(sc, baseY);
        int hw = r(sc, w / 2);
        int fh = r(sc, h);

        path.moveTo(bx, by2); // dasar tengah

        // Sisi kiri — melengkung ke atas dan ke kiri
        path.curveTo(
            bx - hw * 1.2, by2 - fh * 0.3,
            bx - hw * 0.8, by2 - fh * 0.7,
            bx,            by2 - fh         // puncak
        );
        // Sisi kanan — mirror
        path.curveTo(
            bx + hw * 0.8, by2 - fh * 0.7,
            bx + hw * 1.2, by2 - fh * 0.3,
            bx,            by2
        );
        path.closePath();
        g.fill(path);

        // Lidah api kecil kiri
        Path2D fleft = new Path2D.Float();
        fleft.moveTo(bx - hw * 0.5, by2);
        fleft.curveTo(bx - hw * 1.5, by2 - fh * 0.4, bx - hw * 1.1, by2 - fh * 0.8, bx - hw * 0.3, by2 - fh * 0.5);
        fleft.curveTo(bx - hw * 0.1, by2 - fh * 0.2, bx - hw * 0.3, by2 - fh * 0.05, bx - hw * 0.5, by2);
        fleft.closePath();
        g.fill(fleft);

        // Lidah api kecil kanan
        Path2D fright = new Path2D.Float();
        fright.moveTo(bx + hw * 0.5, by2);
        fright.curveTo(bx + hw * 1.5, by2 - fh * 0.4, bx + hw * 1.1, by2 - fh * 0.8, bx + hw * 0.3, by2 - fh * 0.5);
        fright.curveTo(bx + hw * 0.1, by2 - fh * 0.2, bx + hw * 0.3, by2 - fh * 0.05, bx + hw * 0.5, by2);
        fright.closePath();
        g.fill(fright);
    }

    /** Gambar menara pengawas api (watch tower) di tengah. */
    private static void drawWatchTower(Graphics2D g, float sc) {
        // Warna dasar
        Color towerSteel  = new Color(220, 220, 220);
        Color towerShadow = new Color(150, 150, 150);
        Color towerRed    = new Color(200, 30, 30);
        Color towerDark   = new Color(80, 80, 80);

        // ── Kaki/tiang menara (X-brace truss) ────────────────────────────────
        g.setStroke(new BasicStroke(sc * 4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(towerRed);
        // Tiang kiri-kanan miring
        g.drawLine(r(sc,106), r(sc,165), r(sc,118), r(sc,138));
        g.drawLine(r(sc,150), r(sc,165), r(sc,138), r(sc,138));
        // Diagonal silang
        g.drawLine(r(sc,106), r(sc,145), r(sc,150), r(sc,165));
        g.drawLine(r(sc,150), r(sc,145), r(sc,106), r(sc,165));
        // Tiang vertikal bawah tengah
        g.setColor(towerShadow);
        g.setStroke(new BasicStroke(sc * 5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(r(sc,114), r(sc,165), r(sc,114), r(sc,140));
        g.drawLine(r(sc,142), r(sc,165), r(sc,142), r(sc,140));

        // ── Platform / lantai ─────────────────────────────────────────────────
        g.setColor(towerShadow);
        g.fillRect(r(sc,105), r(sc,136), r(sc,46), r(sc,5));
        g.setColor(towerSteel);
        g.fillRect(r(sc,106), r(sc,134), r(sc,44), r(sc,4));

        // ── Pagar platform ───────────────────────────────────────────────────
        g.setColor(towerSteel);
        g.setStroke(new BasicStroke(sc * 2.5f));
        // Kiri
        g.drawLine(r(sc,108), r(sc,134), r(sc,108), r(sc,126));
        // Kanan
        g.drawLine(r(sc,148), r(sc,134), r(sc,148), r(sc,126));
        // Atas
        g.drawLine(r(sc,108), r(sc,126), r(sc,148), r(sc,126));

        // ── Badan kabin/ruang pengawas ────────────────────────────────────────
        // Shadow
        g.setColor(towerDark);
        g.fillRoundRect(r(sc,107), r(sc,110), r(sc,42), r(sc,26), r(sc,4), r(sc,4));
        // Body
        g.setColor(towerSteel);
        g.fillRoundRect(r(sc,108), r(sc,109), r(sc,40), r(sc,25), r(sc,4), r(sc,4));
        // Jendela (memancarkan cahaya merah/oranye)
        g.setColor(new Color(255, 80, 0, 200));
        g.fillRoundRect(r(sc,114), r(sc,114), r(sc,10), r(sc,10), r(sc,2), r(sc,2));
        g.fillRoundRect(r(sc,132), r(sc,114), r(sc,10), r(sc,10), r(sc,2), r(sc,2));
        // Glow jendela
        g.setColor(new Color(255, 140, 0, 80));
        g.fillRoundRect(r(sc,112), r(sc,112), r(sc,14), r(sc,14), r(sc,3), r(sc,3));
        g.fillRoundRect(r(sc,130), r(sc,112), r(sc,14), r(sc,14), r(sc,3), r(sc,3));
        // Atap kabin
        g.setColor(towerShadow);
        g.fillRect(r(sc,106), r(sc,107), r(sc,44), r(sc,4));
        g.setColor(towerDark);
        int[] roofX = {r(sc,105), r(sc,151), r(sc,145), r(sc,111)};
        int[] roofY = {r(sc,107), r(sc,107), r(sc,103), r(sc,103)};
        g.fillPolygon(roofX, roofY, 4);
    }

    /** Gambar mini shield dengan icon api di bagian bawah badge. */
    private static void drawMiniShield(Graphics2D g, float sc, int cx, int cy) {
        int sw = r(sc, 22);
        int sh = r(sc, 26);
        int sx = r(sc, cx) - sw / 2;
        int sy = r(sc, cy) - sh / 2;

        // Shield shape
        Path2D shield = new Path2D.Float();
        shield.moveTo(sx, sy);
        shield.lineTo(sx + sw, sy);
        shield.lineTo(sx + sw, sy + sh * 0.6);
        shield.quadTo(sx + sw, sy + sh, sx + sw / 2f, sy + sh);
        shield.quadTo(sx, sy + sh, sx, sy + sh * 0.6);
        shield.closePath();

        g.setColor(new Color(180, 20, 20));
        g.fill(shield);
        g.setColor(new Color(255, 80, 80));
        g.setStroke(new BasicStroke(sc * 2f));
        g.draw(shield);

        // Api kecil di dalam shield
        g.setColor(new Color(255, 200, 50));
        Path2D flame = new Path2D.Float();
        int fcx = r(sc, cx);
        int fcy = r(sc, cy + 8);
        int fw = r(sc, 6);
        int fh = r(sc, 10);
        flame.moveTo(fcx, fcy + fh / 2f);
        flame.curveTo(fcx - fw, fcy, fcx - fw / 2f, fcy - fh * 0.6, fcx, fcy - fh / 2f);
        flame.curveTo(fcx + fw / 2f, fcy - fh * 0.6, fcx + fw, fcy, fcx, fcy + fh / 2f);
        flame.closePath();
        g.fill(flame);
    }

    public static void setWindowIcon(Window window) {
        if (appIcon == null) {
            appIcon = createFireIcon(32).getImage();
        }
        if (window != null) {
            window.setIconImage(appIcon);
        }
    }

    public static JPanel createBrandedPanel() {
        return new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                GradientPaint gradient = new GradientPaint(
                        0, 0, PRIMARY_DARK,
                        getWidth(), getHeight(), PRIMARY
                );
                g2.setPaint(gradient);
                g2.fillRect(0, 0, getWidth(), getHeight());

                g2.setColor(new Color(255, 255, 255, 30));
                g2.fillOval(-40, getHeight() - 120, 160, 160);
                g2.fillOval(getWidth() - 80, -40, 120, 120);

                g2.dispose();
            }
        };
    }
}
