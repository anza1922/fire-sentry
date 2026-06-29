package com.firesentry.view.panel;

import com.firesentry.dao.FireReportDAO;
import com.firesentry.view.theme.UITheme;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.labels.StandardPieSectionLabelGenerator;
import org.jfree.chart.plot.PiePlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.general.DefaultPieDataset;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;

public class RiskAnalysisPanel extends JPanel {

    private static final Logger log = LoggerFactory.getLogger(RiskAnalysisPanel.class);
    private final FireReportDAO reportDAO = new FireReportDAO();
    private final MapPanel mapPanel = new MapPanel();
    private final DefaultTableModel locationTableModel;

    private final JLabel statRendah = new JLabel("0");
    private final JLabel statSedang = new JLabel("0");
    private final JLabel statTinggi = new JLabel("0");
    private final JLabel statSangatTinggi = new JLabel("0");

    private ChartPanel chartPanel;
    private ChartPanel trendChartPanel;

    public RiskAnalysisPanel() {
        setLayout(new BorderLayout(0, 16));
        setBackground(UITheme.BACKGROUND);
        setBorder(new EmptyBorder(24, 28, 24, 28));

        add(UITheme.createPageHeader(
                "Analisis Risiko Kebakaran",
                "Statistik, trend bulanan, peta lokasi, dan area paling rawan"
        ), BorderLayout.NORTH);

        locationTableModel = new DefaultTableModel(
                new Object[]{"Lokasi", "Jumlah Laporan", "Rata-rata Skor Risiko"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable locationTable = new JTable(locationTableModel);
        UITheme.styleTable(locationTable);

        JPanel overviewTab = new JPanel(new BorderLayout(0, 16));
        overviewTab.setOpaque(false);
        overviewTab.add(buildStatsPanel(), BorderLayout.NORTH);
        overviewTab.add(buildOverviewCharts(locationTable), BorderLayout.CENTER);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UITheme.FONT_BODY);
        tabs.addTab("Ringkasan", overviewTab);
        tabs.addTab("Trend Bulanan", buildTrendPanel());
        tabs.addTab("Peta Lokasi", mapPanel);

        add(tabs, BorderLayout.CENTER);

        JButton refreshButton = UITheme.createSecondaryButton("Refresh Analisis");
        refreshButton.addActionListener(e -> loadData());
        JPanel southPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        southPanel.setOpaque(false);
        southPanel.add(refreshButton);
        add(southPanel, BorderLayout.SOUTH);

        new javax.swing.SwingWorker<Void,Void>(){@Override protected Void doInBackground(){try{loadData();}catch(Exception e){} return null;}}.execute();
    }

    private JPanel buildOverviewCharts(JTable locationTable) {
        chartPanel = new ChartPanel(null);
        chartPanel.setBackground(UITheme.SURFACE);
        chartPanel.setBorder(UITheme.cardBorder());
        chartPanel.setPreferredSize(new Dimension(400, 300));

        JPanel tableContainer = new JPanel(new BorderLayout());
        tableContainer.setBackground(UITheme.SURFACE);
        tableContainer.setBorder(UITheme.cardBorder());
        JLabel tableTitle = new JLabel("Area Paling Rawan (Top 10)");
        tableTitle.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 14));
        tableTitle.setBorder(new EmptyBorder(0, 0, 8, 0));
        tableContainer.add(tableTitle, BorderLayout.NORTH);
        JScrollPane tableScroll = new JScrollPane(locationTable);
        tableScroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));
        tableScroll.getViewport().setBackground(UITheme.SURFACE);
        tableContainer.add(tableScroll, BorderLayout.CENTER);

        JPanel centerPanel = new JPanel(new GridLayout(1, 2, 16, 0));
        centerPanel.setOpaque(false);
        centerPanel.add(chartPanel);
        centerPanel.add(tableContainer);
        return centerPanel;
    }

    private JPanel buildTrendPanel() {
        trendChartPanel = new ChartPanel(null);
        trendChartPanel.setBackground(UITheme.SURFACE);
        trendChartPanel.setBorder(UITheme.cardBorder());
        trendChartPanel.setPreferredSize(new Dimension(600, 350));
        return trendChartPanel;
    }

    private JPanel buildStatsPanel() {
        JPanel panel = new JPanel(new GridLayout(1, 4, 12, 0));
        panel.setOpaque(false);
        panel.add(wrapStatCard(UITheme.createStatCard("Level RENDAH", "0", UITheme.SUCCESS), statRendah));
        panel.add(wrapStatCard(UITheme.createStatCard("Level SEDANG", "0", UITheme.WARNING), statSedang));
        panel.add(wrapStatCard(UITheme.createStatCard("Level TINGGI", "0", UITheme.ACCENT), statTinggi));
        panel.add(wrapStatCard(UITheme.createStatCard("Level SANGAT TINGGI", "0", UITheme.DANGER), statSangatTinggi));
        return panel;
    }

    private JPanel wrapStatCard(JPanel card, JLabel valueLabel) {
        Component[] components = card.getComponents();
        if (components.length > 0 && components[0] instanceof JLabel original) {
            valueLabel.setFont(original.getFont());
            valueLabel.setForeground(original.getForeground());
            card.remove(original);
            card.add(valueLabel, BorderLayout.NORTH);
        }
        return card;
    }

    private void loadData() {
        new javax.swing.SwingWorker<RiskData, Void>() {
            @Override
            protected RiskData doInBackground() throws Exception {
                RiskData d = new RiskData();
                d.riskCounts    = reportDAO.countByRiskLevel();
                d.topLocations  = reportDAO.getTopRiskLocations(10);
                d.trend         = reportDAO.getMonthlyTrendLabels(12);
                d.gpsReports    = reportDAO.getReportsWithCoordinates();
                return d;
            }
            @Override
            protected void done() {
                try {
                    RiskData d = get();
                    statRendah.setText(String.valueOf(d.riskCounts[0]));
                    statSedang.setText(String.valueOf(d.riskCounts[1]));
                    statTinggi.setText(String.valueOf(d.riskCounts[2]));
                    statSangatTinggi.setText(String.valueOf(d.riskCounts[3]));
                    updatePieChart(d.riskCounts);
                    locationTableModel.setRowCount(0);
                    for (Object[] row : d.topLocations)
                        locationTableModel.addRow(new Object[]{row[0], row[1], String.format("%.1f", (double) row[2])});
                    updateTrendChart(d.trend);
                    mapPanel.setReports(d.gpsReports);
                } catch (java.util.concurrent.ExecutionException ex) {
                    log.error("Gagal memuat data analisis", ex.getCause());
                    JOptionPane.showMessageDialog(RiskAnalysisPanel.this,
                            "Gagal memuat data analisis:\n" + ex.getCause().getMessage(),
                            "Kesalahan Database", JOptionPane.ERROR_MESSAGE);
                } catch (Exception ex) { Thread.currentThread().interrupt(); }
            }
        }.execute();
    }

    private static class RiskData {
        int[] riskCounts;
        java.util.List<Object[]> topLocations = java.util.List.of();
        java.util.List<String[]> trend         = java.util.List.of();
        java.util.List<com.firesentry.model.FireReport> gpsReports = java.util.List.of();
    }

    private void updatePieChart(int[] counts) {
        DefaultPieDataset<String> dataset = new DefaultPieDataset<>();
        String[] labels = {"RENDAH", "SEDANG", "TINGGI", "SANGAT TINGGI"};
        Color[] colors = {UITheme.SUCCESS, UITheme.WARNING, UITheme.ACCENT, UITheme.DANGER};
        boolean hasData = false;
        for (int i = 0; i < counts.length; i++) {
            if (counts[i] > 0) {
                dataset.setValue(labels[i], counts[i]);
                hasData = true;
            }
        }
        if (!hasData) {
            dataset.setValue("Belum ada data", 1);
        }

        JFreeChart chart = ChartFactory.createPieChart(
                "Distribusi Level Risiko", dataset, true, true, false);
        PiePlot<?> plot = (PiePlot<?>) chart.getPlot();
        plot.setBackgroundPaint(UITheme.SURFACE);
        plot.setOutlineVisible(false);
        plot.setLabelGenerator(new StandardPieSectionLabelGenerator("{0}: {1} ({2})"));
        plot.setShadowPaint(null);
        for (int i = 0; i < Math.min(counts.length, colors.length); i++) {
            if (counts[i] > 0) {
                plot.setSectionPaint(labels[i], colors[i]);
            }
        }
        chartPanel.setChart(chart);
    }

    private void updateTrendChart(List<String[]> trend) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        if (trend.isEmpty()) {
            dataset.addValue(0, "Laporan", "-");
        } else {
            for (String[] row : trend) {
                String month = row[0].substring(Math.max(0, row[0].length() - 5));
                int total = Integer.parseInt(row[1]);
                dataset.addValue(total, "Laporan", month);
            }
        }

        JFreeChart chart = ChartFactory.createBarChart(
                "Trend Laporan 12 Bulan Terakhir",
                "Bulan", "Jumlah Laporan",
                dataset, PlotOrientation.VERTICAL,
                false, true, false);
        chart.setBackgroundPaint(UITheme.SURFACE);
        chart.getTitle().setPaint(UITheme.TEXT_PRIMARY);

        var plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(new Color(248, 249, 250));
        plot.setDomainGridlinePaint(UITheme.BORDER);
        plot.setRangeGridlinePaint(UITheme.BORDER);

        BarRenderer renderer = (BarRenderer) plot.getRenderer();
        renderer.setBarPainter(new StandardBarPainter());
        renderer.setSeriesPaint(0, UITheme.PRIMARY);
        renderer.setShadowVisible(false);
        renderer.setDrawBarOutline(false);

        trendChartPanel.setChart(chart);
    }
}
