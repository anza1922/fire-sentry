package com.firesentry.view.panel;

import com.firesentry.model.Hotspot;
import com.firesentry.model.RiskPrediction;
import com.firesentry.service.PredictiveAnalyticsService;
import com.firesentry.view.theme.UITheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.sql.SQLException;
import java.util.List;

/**
 * Panel Predictive Analytics - Menampilkan analisis prediktif risiko kebakaran.
 *
 * Fitur:
 * - Hotspot detection dengan visualisasi level risiko
 * - Risk prediction per lokasi
 * - Early warning system
 * - Seasonal pattern analysis
 * - Trend analysis
 */
public class PredictiveAnalyticsPanel extends JPanel {

    private static final Color CRITICAL_BG = new Color(220, 38, 38);
    private static final Color HIGH_BG = new Color(234, 88, 12);
    private static final Color MEDIUM_BG = new Color(161, 98, 7);
    private static final Color LOW_BG = new Color(22, 163, 74);
    private static final Color CARD_BG = new Color(255, 255, 255);
    private static final Color ACCENT = new Color(79, 70, 229);

    private final PredictiveAnalyticsService analyticsService;
    private final JScrollPane scrollPane;
    private final JPanel contentPanel;
    private final JButton refreshButton;
    private final JLabel statusLabel;

    public PredictiveAnalyticsPanel() {
        this.analyticsService = new PredictiveAnalyticsService();
        setLayout(new BorderLayout(0, 0));
        setBackground(UITheme.BACKGROUND);
        setBorder(new EmptyBorder(24, 28, 24, 28));

        // Header
        add(buildHeader(), BorderLayout.NORTH);

        // Content
        contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBackground(UITheme.BACKGROUND);

        scrollPane = new JScrollPane(contentPanel);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        add(scrollPane, BorderLayout.CENTER);

        // Footer with refresh button
        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(12, 0, 0, 0));

        refreshButton = buildRefreshButton();
        statusLabel = new JLabel("Memuat data...");
        statusLabel.setFont(new Font(UITheme.getUiFontName(), Font.PLAIN, 12));
        statusLabel.setForeground(UITheme.TEXT_SECONDARY);

        JPanel footerRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footerRight.setOpaque(false);
        footerRight.add(statusLabel);
        footerRight.add(refreshButton);

        footer.add(footerRight, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);

        // Load initial data
        loadAnalyticsData();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 0, 16, 0));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        left.setOpaque(false);

        // Icon
        JLabel iconLabel = new JLabel("📊");
        iconLabel.setFont(new Font(UITheme.getUiFontName(), Font.PLAIN, 32));

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);
        JLabel titleLbl = new JLabel("Analisis Prediktif");
        titleLbl.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 18));
        titleLbl.setForeground(UITheme.TEXT_PRIMARY);
        JLabel subLbl = new JLabel("Prediksi risiko kebakaran berdasarkan data historis");
        subLbl.setFont(new Font(UITheme.getUiFontName(), Font.PLAIN, 12));
        subLbl.setForeground(UITheme.TEXT_SECONDARY);
        titleBox.add(titleLbl);
        titleBox.add(Box.createVerticalStrut(2));
        titleBox.add(subLbl);

        left.add(iconLabel);
        left.add(titleBox);

        header.add(left, BorderLayout.WEST);

        // Separator
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(header, BorderLayout.CENTER);
        JPanel sep = new JPanel();
        sep.setBackground(UITheme.BORDER);
        sep.setPreferredSize(new Dimension(0, 1));
        wrapper.add(sep, BorderLayout.SOUTH);

        return wrapper;
    }

    private JButton buildRefreshButton() {
        JButton btn = new JButton("🔄 Refresh Data") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = getModel().isRollover() ? new Color(230, 232, 255) : new Color(240, 242, 255);
                if (getModel().isPressed()) bg = new Color(210, 215, 255);
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.setColor(new Color(180, 190, 240));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                g2.setColor(ACCENT);
                g2.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 12));
                FontMetrics fm = g2.getFontMetrics();
                int tx = (getWidth() - fm.stringWidth(getText())) / 2;
                int ty = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(getText(), tx, ty);
                g2.dispose();
            }
        };
        btn.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(140, 32));
        btn.addActionListener(this::handleRefresh);
        return btn;
    }

    private void handleRefresh(ActionEvent e) {
        loadAnalyticsData();
    }

    private void loadAnalyticsData() {
        refreshButton.setEnabled(false);
        statusLabel.setText("Memuat data...");

        SwingWorker<AnalyticsData, Void> worker = new SwingWorker<>() {
            @Override
            protected AnalyticsData doInBackground() throws SQLException {
                List<Hotspot> hotspots = analyticsService.detectHotspots();
                List<RiskPrediction> predictions = analyticsService.predictAllRisks();
                List<String> warnings = analyticsService.generateEarlyWarnings();
                int[] seasonalPattern = analyticsService.getSeasonalPattern();
                int[] highRiskMonths = analyticsService.getHighRiskMonths();

                return new AnalyticsData(hotspots, predictions, warnings, seasonalPattern, highRiskMonths);
            }

            @Override
            protected void done() {
                refreshButton.setEnabled(true);
                try {
                    AnalyticsData data = get();
                    displayAnalytics(data);
                    statusLabel.setText("Data terakhir diupdate: " + java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")));
                } catch (Exception ex) {
                    displayError("Gagal memuat data: " + ex.getMessage());
                    statusLabel.setText("Error memuat data");
                }
            }
        };
        worker.execute();
    }

    private void displayAnalytics(AnalyticsData data) {
        contentPanel.removeAll();

        // Early Warnings Section
        if (!data.warnings.isEmpty()) {
            contentPanel.add(buildSectionHeader("⚠️ Peringatan Dini"));
            for (String warning : data.warnings) {
                contentPanel.add(buildWarningCard(warning));
            }
            contentPanel.add(Box.createVerticalStrut(16));
        }

        // Hotspots Section
        contentPanel.add(buildSectionHeader("🔥 Hotspot Area Rawan"));
        if (data.hotspots.isEmpty()) {
            contentPanel.add(buildEmptyCard("Belum ada data hotspot yang cukup"));
        } else {
            for (Hotspot hotspot : data.hotspots) {
                contentPanel.add(buildHotspotCard(hotspot));
            }
        }
        contentPanel.add(Box.createVerticalStrut(16));

        // Risk Predictions Section
        contentPanel.add(buildSectionHeader("📈 Prediksi Risiko per Lokasi"));
        if (data.predictions.isEmpty()) {
            contentPanel.add(buildEmptyCard("Belum ada data prediksi yang tersedia"));
        } else {
            for (RiskPrediction prediction : data.predictions) {
                contentPanel.add(buildPredictionCard(prediction));
            }
        }
        contentPanel.add(Box.createVerticalStrut(16));

        // Seasonal Pattern Section
        contentPanel.add(buildSectionHeader("📅 Pola Musiman"));
        contentPanel.add(buildSeasonalCard(data.seasonalPattern, data.highRiskMonths));

        contentPanel.revalidate();
        contentPanel.repaint();
    }

    private JPanel buildSectionHeader(String title) {
        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        header.setOpaque(false);
        JLabel label = new JLabel(title);
        label.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 14));
        label.setForeground(UITheme.TEXT_PRIMARY);
        header.add(label);
        header.setBorder(new EmptyBorder(0, 0, 8, 0));
        return header;
    }

    private JPanel buildHotspotCard(Hotspot hotspot) {
        JPanel card = new JPanel(new BorderLayout(12, 8));
        card.setBackground(CARD_BG);
        card.setBorder(new EmptyBorder(16, 16, 16, 16));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));

        // Left: Level badge
        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setOpaque(false);
        JLabel levelBadge = new JLabel(hotspot.getHotspotLevel()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = getLevelColor(getText());
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 11));
                FontMetrics fm = g2.getFontMetrics();
                int tx = (getWidth() - fm.stringWidth(getText())) / 2;
                int ty = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(getText(), tx, ty);
                g2.dispose();
            }
        };
        levelBadge.setPreferredSize(new Dimension(80, 28));
        leftPanel.add(levelBadge, BorderLayout.NORTH);

        // Center: Details
        JPanel centerPanel = new JPanel();
        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));
        centerPanel.setOpaque(false);

        JLabel locationLbl = new JLabel(hotspot.getLocation());
        locationLbl.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 13));
        locationLbl.setForeground(UITheme.TEXT_PRIMARY);

        JLabel detailsLbl = new JLabel(String.format("%d kejadian • Skor: %.1f • Rata-rata risiko: %.1f",
                hotspot.getIncidentCount(), hotspot.getHotspotScore(), hotspot.getAverageRiskScore()));
        detailsLbl.setFont(new Font(UITheme.getUiFontName(), Font.PLAIN, 11));
        detailsLbl.setForeground(UITheme.TEXT_SECONDARY);

        if (hotspot.getPrimaryCause() != null) {
            JLabel causeLbl = new JLabel("Penyebab utama: " + hotspot.getPrimaryCause());
            causeLbl.setFont(new Font(UITheme.getUiFontName(), Font.PLAIN, 11));
            causeLbl.setForeground(new Color(100, 100, 100));
            centerPanel.add(causeLbl);
        }

        centerPanel.add(locationLbl);
        centerPanel.add(Box.createVerticalStrut(4));
        centerPanel.add(detailsLbl);

        card.add(leftPanel, BorderLayout.WEST);
        card.add(centerPanel, BorderLayout.CENTER);

        return card;
    }

    private JPanel buildPredictionCard(RiskPrediction prediction) {
        JPanel card = new JPanel(new BorderLayout(12, 8));
        card.setBackground(CARD_BG);
        card.setBorder(new EmptyBorder(12, 16, 12, 16));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));

        // Location
        JLabel locationLbl = new JLabel(prediction.getLocation());
        locationLbl.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 12));
        locationLbl.setForeground(UITheme.TEXT_PRIMARY);

        // Risk level badge
        JLabel riskBadge = new JLabel(prediction.getPredictedRiskLevel()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = getRiskLevelColor(getText());
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 10));
                FontMetrics fm = g2.getFontMetrics();
                int tx = (getWidth() - fm.stringWidth(getText())) / 2;
                int ty = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(getText(), tx, ty);
                g2.dispose();
            }
        };
        riskBadge.setPreferredSize(new Dimension(70, 22));

        // Details
        JPanel detailsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        detailsPanel.setOpaque(false);

        JLabel scoreLbl = new JLabel(String.format("Skor: %.0f", prediction.getPredictedRiskScore()));
        scoreLbl.setFont(new Font(UITheme.getUiFontName(), Font.PLAIN, 11));
        scoreLbl.setForeground(UITheme.TEXT_SECONDARY);

        JLabel trendLbl = new JLabel(getTrendIcon(prediction.getTrendDirection()) + " " + prediction.getTrendDirection());
        trendLbl.setFont(new Font(UITheme.getUiFontName(), Font.PLAIN, 11));
        trendLbl.setForeground(getTrendColor(prediction.getTrendDirection()));

        JLabel confidenceLbl = new JLabel(String.format("Keyakinan: %.0f%%", prediction.getConfidence() * 100));
        confidenceLbl.setFont(new Font(UITheme.getUiFontName(), Font.PLAIN, 11));
        confidenceLbl.setForeground(UITheme.TEXT_SECONDARY);

        detailsPanel.add(riskBadge);
        detailsPanel.add(scoreLbl);
        detailsPanel.add(trendLbl);
        detailsPanel.add(confidenceLbl);

        JPanel centerPanel = new JPanel();
        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));
        centerPanel.setOpaque(false);
        centerPanel.add(locationLbl);
        centerPanel.add(Box.createVerticalStrut(4));
        centerPanel.add(detailsPanel);

        card.add(centerPanel, BorderLayout.CENTER);

        return card;
    }

    private JPanel buildWarningCard(String warning) {
        JPanel card = new JPanel(new BorderLayout(8, 0));
        card.setBackground(new Color(255, 245, 235));
        card.setBorder(BorderFactory.createLineBorder(new Color(255, 170, 100), 1));
        card.setBorder(new EmptyBorder(12, 16, 12, 16));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));

        JLabel icon = new JLabel("⚠️");
        icon.setFont(new Font(UITheme.getUiFontName(), Font.PLAIN, 16));

        JLabel text = new JLabel(warning);
        text.setFont(new Font(UITheme.getUiFontName(), Font.PLAIN, 12));
        text.setForeground(new Color(120, 80, 0));

        card.add(icon, BorderLayout.WEST);
        card.add(text, BorderLayout.CENTER);

        return card;
    }

    private JPanel buildSeasonalCard(int[] pattern, int[] highRiskMonths) {
        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setBackground(CARD_BG);
        card.setBorder(new EmptyBorder(16, 16, 16, 16));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 200));

        // Chart panel
        JPanel chartPanel = new JPanel(new GridLayout(1, 12, 4, 0));
        chartPanel.setOpaque(false);

        int maxCount = 0;
        for (int count : pattern) {
            if (count > maxCount) maxCount = count;
        }

        String[] monthNames = {"Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des"};
        for (int monthIndex = 0; monthIndex < 12; monthIndex++) {
            final int i = monthIndex;
            JPanel barPanel = new JPanel(new BorderLayout());
            barPanel.setOpaque(false);

            int height = maxCount > 0 ? (int) ((pattern[i] / (double) maxCount) * 80) : 0;
            final boolean isHighRisk = java.util.Arrays.stream(highRiskMonths).anyMatch(month -> month == i + 1);
            final int barHeight = height;

            JPanel bar = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(isHighRisk ? CRITICAL_BG : ACCENT);
                    g2.fillRoundRect(0, getHeight() - barHeight, getWidth(), barHeight, 4, 4);
                    g2.dispose();
                }
            };
            bar.setPreferredSize(new Dimension(30, 80));
            bar.setOpaque(false);

            JLabel monthLbl = new JLabel(monthNames[i]);
            monthLbl.setFont(new Font(UITheme.getUiFontName(), Font.PLAIN, 9));
            monthLbl.setForeground(isHighRisk ? CRITICAL_BG : UITheme.TEXT_SECONDARY);
            monthLbl.setHorizontalAlignment(SwingConstants.CENTER);

            barPanel.add(bar, BorderLayout.CENTER);
            barPanel.add(monthLbl, BorderLayout.SOUTH);

            chartPanel.add(barPanel);
        }

        // Legend
        JPanel legendPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        legendPanel.setOpaque(false);

        JLabel normalLegend = new JLabel("● Normal");
        normalLegend.setFont(new Font(UITheme.getUiFontName(), Font.PLAIN, 11));
        normalLegend.setForeground(ACCENT);

        JLabel highRiskLegend = new JLabel("● Risiko Tinggi");
        highRiskLegend.setFont(new Font(UITheme.getUiFontName(), Font.PLAIN, 11));
        highRiskLegend.setForeground(CRITICAL_BG);

        legendPanel.add(normalLegend);
        legendPanel.add(highRiskLegend);

        card.add(chartPanel, BorderLayout.CENTER);
        card.add(legendPanel, BorderLayout.SOUTH);

        return card;
    }

    private JPanel buildEmptyCard(String message) {
        JPanel card = new JPanel();
        card.setBackground(new Color(245, 245, 250));
        card.setBorder(new EmptyBorder(20, 20, 20, 20));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

        JLabel label = new JLabel(message);
        label.setFont(new Font(UITheme.getUiFontName(), Font.ITALIC, 12));
        label.setForeground(UITheme.TEXT_SECONDARY);

        card.add(label);
        return card;
    }

    private void displayError(String message) {
        contentPanel.removeAll();
        JPanel errorCard = new JPanel();
        errorCard.setBackground(new Color(255, 235, 238));
        errorCard.setBorder(BorderFactory.createLineBorder(new Color(220, 100, 100), 1));
        errorCard.setBorder(new EmptyBorder(16, 16, 16, 16));
        errorCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

        JLabel errorLbl = new JLabel("❌ " + message);
        errorLbl.setFont(new Font(UITheme.getUiFontName(), Font.PLAIN, 12));
        errorLbl.setForeground(new Color(180, 50, 50));

        errorCard.add(errorLbl);
        contentPanel.add(errorCard);
        contentPanel.revalidate();
        contentPanel.repaint();
    }

    private Color getLevelColor(String level) {
        return switch (level) {
            case "CRITICAL" -> CRITICAL_BG;
            case "HIGH" -> HIGH_BG;
            case "MEDIUM" -> MEDIUM_BG;
            default -> LOW_BG;
        };
    }

    private Color getRiskLevelColor(String level) {
        return switch (level) {
            case "SANGAT TINGGI" -> CRITICAL_BG;
            case "TINGGI" -> HIGH_BG;
            case "SEDANG" -> MEDIUM_BG;
            default -> LOW_BG;
        };
    }

    private String getTrendIcon(String trend) {
        return switch (trend) {
            case "INCREASING" -> "📈";
            case "DECREASING" -> "📉";
            default -> "➡️";
        };
    }

    private Color getTrendColor(String trend) {
        return switch (trend) {
            case "INCREASING" -> CRITICAL_BG;
            case "DECREASING" -> LOW_BG;
            default -> UITheme.TEXT_SECONDARY;
        };
    }

    private record AnalyticsData(
            List<Hotspot> hotspots,
            List<RiskPrediction> predictions,
            List<String> warnings,
            int[] seasonalPattern,
            int[] highRiskMonths
    ) {}
}
