package com.firesentry.view.panel;

import com.firesentry.dao.FireReportDAO;
import com.firesentry.model.FireReport;
import com.firesentry.model.Permission;
import com.firesentry.model.ReportFilter;
import com.firesentry.model.User;
import com.firesentry.view.theme.UITheme;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.general.DefaultPieDataset;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class DashboardPanel extends JPanel {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final FireReportDAO reportDAO = new FireReportDAO();
    private final User currentUser;

    private final JLabel lblTotalLaporan = statValue("0");
    private final JLabel lblHariIni = statValue("0");
    private final JLabel lblPending = statValue("0");
    private final JLabel lblKritis = statValue("0");
    private final JLabel lblBulanIni = statValue("0");
    private final JLabel lblRataSkor = statValue("0");

    private final DefaultTableModel recentModel;
    private final DefaultTableModel criticalModel;
    private ChartPanel trendChartPanel;
    private ChartPanel causeChartPanel;
    private ChartPanel severityChartPanel;

    public DashboardPanel(User user) {
        this.currentUser = user;
        setLayout(new BorderLayout(0, 16));
        setBackground(UITheme.BACKGROUND);
        setBorder(new EmptyBorder(24, 28, 24, 28));

        add(UITheme.createPageHeader("Dashboard",
                "Selamat datang, " + user.getFullName() + "."), BorderLayout.NORTH);

        recentModel = new DefaultTableModel(
                new Object[]{"ID", "Lokasi", "Tanggal", "Pelapor", "Keparahan", "Level Risiko", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        criticalModel = new DefaultTableModel(
                new Object[]{"ID", "Lokasi", "Tanggal", "Skor", "Pelapor"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        JPanel center = new JPanel(new BorderLayout(0, 16));
        center.setOpaque(false);
        center.add(buildStatsPanel(), BorderLayout.NORTH);
        center.add(buildMainContent(), BorderLayout.CENTER);

        JScrollPane scroll = new JScrollPane(center,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UITheme.BACKGROUND);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);

        JButton refreshBtn = UITheme.createSecondaryButton("Refresh");
        refreshBtn.addActionListener(e -> loadData());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        south.setOpaque(false);
        south.add(refreshBtn);
        add(south, BorderLayout.SOUTH);

        // Load data di background thread agar tidak memblokir EDT saat konstruksi
        new javax.swing.SwingWorker<Void,Void>(){@Override protected Void doInBackground(){try{loadData();}catch(Exception e){} return null;}}.execute();
    }

    private JPanel buildMainContent() {
        JPanel top = new JPanel(new GridLayout(1, 2, 16, 0));
        top.setOpaque(false);

        trendChartPanel = new ChartPanel(null);
        trendChartPanel.setBackground(UITheme.SURFACE);
        trendChartPanel.setBorder(UITheme.cardBorder());
        trendChartPanel.setPreferredSize(new Dimension(400, 260));

        JPanel bottom = buildTablesPanel();
        JPanel wrapper = new JPanel(new BorderLayout(0, 16));
        wrapper.setOpaque(false);

        JPanel chartWrapper = new JPanel(new BorderLayout());
        chartWrapper.setOpaque(false);
        JLabel chartTitle = new JLabel("Trend Laporan 12 Bulan Terakhir");
        chartTitle.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 14));
        chartTitle.setBorder(new EmptyBorder(0, 0, 8, 0));
        chartWrapper.add(chartTitle, BorderLayout.NORTH);
        chartWrapper.add(trendChartPanel, BorderLayout.CENTER);

        top.add(chartWrapper);

        JPanel statRight = new JPanel(new GridLayout(2, 2, 12, 12));
        statRight.setOpaque(false);
        statRight.add(createMiniCard("Total Laporan", lblTotalLaporan, UITheme.PRIMARY));
        statRight.add(createMiniCard("Bulan Ini", lblBulanIni, UITheme.SUCCESS));
        statRight.add(createMiniCard("Hari Ini", lblHariIni, UITheme.WARNING));
        statRight.add(createMiniCard("Rata-rata Skor", lblRataSkor, UITheme.ACCENT));

        JPanel statRightCard = new JPanel(new BorderLayout());
        statRightCard.setBackground(UITheme.SURFACE);
        statRightCard.setBorder(UITheme.cardBorder());
        JLabel statTitle = new JLabel("Statistik Cepat");
        statTitle.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 14));
        statTitle.setBorder(new EmptyBorder(0, 0, 8, 0));
        statRightCard.add(statTitle, BorderLayout.NORTH);
        statRightCard.add(statRight, BorderLayout.CENTER);

        top.add(statRightCard);

        wrapper.add(top, BorderLayout.NORTH);

        // ── Baris chart tambahan: Penyebab + Keparahan ────────────────────
        causeChartPanel = new ChartPanel(null);
        causeChartPanel.setBackground(UITheme.SURFACE);
        causeChartPanel.setBorder(UITheme.cardBorder());
        causeChartPanel.setPreferredSize(new Dimension(0, 240));

        severityChartPanel = new ChartPanel(null);
        severityChartPanel.setBackground(UITheme.SURFACE);
        severityChartPanel.setBorder(UITheme.cardBorder());
        severityChartPanel.setPreferredSize(new Dimension(0, 240));

        JPanel chartRow2 = new JPanel(new GridLayout(1, 2, 16, 0));
        chartRow2.setOpaque(false);

        JPanel causeWrapper = wrapWithTitle("Penyebab Kebakaran Terbanyak", causeChartPanel);
        JPanel sevWrapper   = wrapWithTitle("Distribusi Tingkat Keparahan", severityChartPanel);
        chartRow2.add(causeWrapper);
        chartRow2.add(sevWrapper);

        JPanel midSection = new JPanel(new BorderLayout(0, 16));
        midSection.setOpaque(false);
        midSection.add(chartRow2, BorderLayout.NORTH);
        midSection.add(bottom, BorderLayout.CENTER);

        wrapper.add(midSection, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel createMiniCard(String label, JLabel valueLabel, Color accent) {
        JPanel card = new JPanel(new BorderLayout(0, 4));
        card.setBackground(UITheme.SURFACE);
        card.setBorder(new javax.swing.border.CompoundBorder(
                new javax.swing.border.MatteBorder(0, 4, 0, 0, accent),
                new EmptyBorder(12, 14, 12, 14)));
        valueLabel.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 22));
        valueLabel.setForeground(UITheme.TEXT_PRIMARY);
        JLabel lbl = new JLabel(label);
        lbl.setFont(UITheme.FONT_SMALL);
        lbl.setForeground(UITheme.TEXT_SECONDARY);
        card.add(valueLabel, BorderLayout.NORTH);
        card.add(lbl, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildStatsPanel() {
        JPanel panel = new JPanel(new GridLayout(1, 4, 14, 0));
        panel.setOpaque(false);
        panel.add(wrapCard(createCard("Total Laporan", lblTotalLaporan, UITheme.PRIMARY)));
        panel.add(wrapCard(createCard("Laporan Hari Ini", lblHariIni, UITheme.SUCCESS)));
        panel.add(wrapCard(createCard("Menunggu Tindak", lblPending, UITheme.WARNING)));
        panel.add(wrapCard(createCard("Risiko Kritis", lblKritis, UITheme.DANGER)));
        return panel;
    }

    private JPanel createCard(String label, JLabel valueLabel, Color accent) {
        JPanel card = new JPanel(new BorderLayout(0, 6));
        card.setBackground(UITheme.SURFACE);
        card.setBorder(new javax.swing.border.CompoundBorder(
                new javax.swing.border.MatteBorder(0, 4, 0, 0, accent),
                new javax.swing.border.CompoundBorder(
                        new javax.swing.border.LineBorder(UITheme.BORDER, 1, true),
                        new EmptyBorder(16, 16, 16, 16))));
        JLabel lbl = new JLabel(label);
        lbl.setFont(UITheme.FONT_SMALL);
        lbl.setForeground(UITheme.TEXT_SECONDARY);
        card.add(valueLabel, BorderLayout.NORTH);
        card.add(lbl, BorderLayout.CENTER);
        return card;
    }

    private JPanel wrapCard(JPanel card) {
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(card);
        return wrap;
    }

    private JPanel buildTablesPanel() {
        JPanel panel = new JPanel(new GridLayout(1, 2, 14, 0));
        panel.setOpaque(false);

        JTable recentTable = new JTable(recentModel);
        UITheme.styleTable(recentTable);
        recentTable.getColumnModel().getColumn(0).setPreferredWidth(40);
        recentTable.getColumnModel().getColumn(0).setMaxWidth(50);
        recentTable.getColumnModel().getColumn(1).setPreferredWidth(200);
        recentTable.getColumnModel().getColumn(2).setPreferredWidth(150);
        recentTable.getColumnModel().getColumn(3).setPreferredWidth(120);
        recentTable.getColumnModel().getColumn(4).setPreferredWidth(80);
        recentTable.getColumnModel().getColumn(5).setPreferredWidth(110);
        recentTable.getColumnModel().getColumn(6).setPreferredWidth(70);
        recentTable.getColumnModel().getColumn(5).setCellRenderer(UITheme.createRiskLevelRenderer());
        recentTable.getColumnModel().getColumn(6).setCellRenderer(UITheme.createStatusRenderer());
        recentTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        JScrollPane recentScroll = new JScrollPane(recentTable);
        recentScroll.setBorder(UITheme.cardBorder());
        recentScroll.getViewport().setBackground(UITheme.SURFACE);
        recentScroll.setPreferredSize(new Dimension(0, 280));

        JPanel recentCard = new JPanel(new BorderLayout(0, 8));
        recentCard.setBackground(UITheme.SURFACE);
        recentCard.setBorder(UITheme.cardBorder());
        JLabel recentTitle = new JLabel("10 Laporan Terbaru");
        recentTitle.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 14));
        recentCard.add(recentTitle, BorderLayout.NORTH);
        recentCard.add(recentScroll, BorderLayout.CENTER);

        JTable criticalTable = new JTable(criticalModel);
        UITheme.styleTable(criticalTable);
        criticalTable.getColumnModel().getColumn(0).setPreferredWidth(40);
        criticalTable.getColumnModel().getColumn(0).setMaxWidth(50);
        criticalTable.getColumnModel().getColumn(1).setPreferredWidth(200);
        criticalTable.getColumnModel().getColumn(2).setPreferredWidth(130);
        criticalTable.getColumnModel().getColumn(3).setPreferredWidth(50);
        criticalTable.getColumnModel().getColumn(3).setMaxWidth(60);
        criticalTable.getColumnModel().getColumn(4).setPreferredWidth(110);
        criticalTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        JScrollPane criticalScroll = new JScrollPane(criticalTable);
        criticalScroll.setBorder(UITheme.cardBorder());
        criticalScroll.getViewport().setBackground(UITheme.SURFACE);
        criticalScroll.setPreferredSize(new Dimension(0, 280));

        JPanel criticalCard = new JPanel(new BorderLayout(0, 8));
        criticalCard.setBackground(UITheme.SURFACE);
        criticalCard.setBorder(UITheme.cardBorder());
        JLabel criticalTitle = new JLabel("Laporan Kritis Belum Ditangani");
        criticalTitle.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 14));
        criticalTitle.setForeground(UITheme.DANGER);
        criticalCard.add(criticalTitle, BorderLayout.NORTH);
        criticalCard.add(criticalScroll, BorderLayout.CENTER);

        panel.add(recentCard);
        panel.add(criticalCard);
        return panel;
    }

    private void loadData() {
        new javax.swing.SwingWorker<DashboardData, Void>() {
            @Override
            protected DashboardData doInBackground() throws Exception {
                DashboardData d = new DashboardData();
                ReportFilter baseFilter = new ReportFilter();
                if (!currentUser.can(Permission.VIEW_ALL_REPORTS))
                    baseFilter.setReporterId(currentUser.getId());

                d.total    = reportDAO.getTotalReports();
                d.bulanIni = reportDAO.getReportsThisMonth();
                d.rataSkor = reportDAO.getAverageRiskScore();

                ReportFilter todayFilter = new ReportFilter();
                if (!currentUser.can(Permission.VIEW_ALL_REPORTS))
                    todayFilter.setReporterId(currentUser.getId());
                todayFilter.setDateFrom(LocalDate.now());
                todayFilter.setDateTo(LocalDate.now());
                d.hariIni = reportDAO.countReports(todayFilter);

                ReportFilter baruFilter = new ReportFilter();
                if (!currentUser.can(Permission.VIEW_ALL_REPORTS))
                    baruFilter.setReporterId(currentUser.getId());
                baruFilter.setStatus("BARU");
                d.pending = reportDAO.countReports(baruFilter);

                ReportFilter diprosesFilter = new ReportFilter();
                if (!currentUser.can(Permission.VIEW_ALL_REPORTS))
                    diprosesFilter.setReporterId(currentUser.getId());
                diprosesFilter.setStatus("DIPROSES");
                d.pending += reportDAO.countReports(diprosesFilter);

                d.critical = reportDAO.getCriticalNewReports();
                if (!currentUser.can(Permission.VIEW_ALL_REPORTS))
                    d.critical = d.critical.stream()
                            .filter(r -> r.getReporterId() == currentUser.getId()).toList();

                d.recent   = reportDAO.searchReportsPaged(baseFilter, 10, 0);
                d.trend    = reportDAO.getMonthlyReportCounts(12);
                d.causes   = reportDAO.getCauseCounts(8);
                d.severities = reportDAO.getSeverityCounts();
                return d;
            }

            @Override
            protected void done() {
                try {
                    DashboardData d = get();

                    // Update semua UI di EDT
                    lblTotalLaporan.setText(String.valueOf(d.total));
                    lblHariIni.setText(String.valueOf(d.hariIni));
                    lblBulanIni.setText(String.valueOf(d.bulanIni));
                    lblRataSkor.setText(String.format("%.1f", d.rataSkor));
                    lblPending.setText(String.valueOf(d.pending));
                    lblKritis.setText(String.valueOf(d.critical.size()));

                    recentModel.setRowCount(0);
                    for (FireReport r : d.recent)
                        recentModel.addRow(new Object[]{r.getId(), r.getLocation(),
                                r.getReportDate() != null ? r.getReportDate().format(DATE_FORMAT) : "-",
                                r.getReporterName(), r.getSeverityLevel(), r.getRiskLevel(), r.getStatus()});

                    criticalModel.setRowCount(0);
                    for (FireReport r : d.critical)
                        criticalModel.addRow(new Object[]{r.getId(), r.getLocation(),
                                r.getReportDate() != null ? r.getReportDate().format(DATE_FORMAT) : "-",
                                r.getRiskScore(), r.getReporterName()});

                    updateTrendChart(d.trend);
                    updateCauseChart(d.causes);
                    updateSeverityChart(d.severities);

                } catch (java.util.concurrent.ExecutionException ex) {
                    JOptionPane.showMessageDialog(DashboardPanel.this,
                            "Gagal memuat data dashboard:\n" + ex.getCause().getMessage(),
                            "Kesalahan Database", JOptionPane.ERROR_MESSAGE);
                } catch (Exception ex) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    /** DTO untuk membawa hasil query dari background thread ke EDT. */
    private static class DashboardData {
        int total, hariIni, bulanIni, pending;
        double rataSkor;
        java.util.List<FireReport> critical = java.util.List.of();
        java.util.List<FireReport> recent   = java.util.List.of();
        java.util.List<String[]>   trend    = java.util.List.of();
        java.util.List<Object[]>   causes   = java.util.List.of();
        java.util.List<Object[]>   severities = java.util.List.of();
    }

    private void updateTrendChart(java.util.List<String[]> trend) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        if (trend.isEmpty()) {
            dataset.addValue(0, "Laporan", "-");
        } else {
            for (String[] row : trend) {
                String label = row[0].substring(Math.max(0, row[0].length() - 5));
                dataset.addValue(Integer.parseInt(row[1]), "Laporan", label);
            }
        }
        JFreeChart chart = ChartFactory.createBarChart(
                null, null, "Jumlah",
                dataset, PlotOrientation.VERTICAL, false, true, false);
        chart.setBackgroundPaint(UITheme.SURFACE);
        var plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(new Color(248, 249, 250));
        plot.setDomainGridlinePaint(UITheme.BORDER);
        plot.setRangeGridlinePaint(UITheme.BORDER);
        var renderer = plot.getRenderer();
        renderer.setSeriesPaint(0, UITheme.PRIMARY);
        if (renderer instanceof org.jfree.chart.renderer.category.BarRenderer br) {
            br.setBarPainter(new StandardBarPainter());
            br.setShadowVisible(false);
        }
        trendChartPanel.setChart(chart);
    }

    private JPanel wrapWithTitle(String title, JComponent content) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(UITheme.SURFACE);
        card.setBorder(UITheme.cardBorder());
        JLabel lbl = new JLabel(title);
        lbl.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 14));
        card.add(lbl, BorderLayout.NORTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private void updateCauseChart(java.util.List<Object[]> causes) {
        org.jfree.data.category.DefaultCategoryDataset ds = new org.jfree.data.category.DefaultCategoryDataset();
        if (causes.isEmpty()) {
            ds.addValue(0, "Laporan", "Belum ada data");
        } else {
            for (Object[] row : causes) {
                String label = row[0].toString();
                if (label.length() > 18) label = label.substring(0, 16) + "…";
                ds.addValue((int) row[1], "Laporan", label);
            }
        }
        org.jfree.chart.JFreeChart chart = org.jfree.chart.ChartFactory.createBarChart(
                null, null, "Jumlah", ds,
                org.jfree.chart.plot.PlotOrientation.HORIZONTAL, false, true, false);
        chart.setBackgroundPaint(UITheme.SURFACE);
        var plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(new Color(248, 249, 250));
        plot.setDomainGridlinePaint(UITheme.BORDER);
        plot.setRangeGridlinePaint(UITheme.BORDER);
        var renderer = (org.jfree.chart.renderer.category.BarRenderer) plot.getRenderer();
        renderer.setBarPainter(new org.jfree.chart.renderer.category.StandardBarPainter());
        renderer.setSeriesPaint(0, UITheme.ACCENT);
        renderer.setShadowVisible(false);
        causeChartPanel.setChart(chart);
    }

    private void updateSeverityChart(java.util.List<Object[]> severities) {
        org.jfree.data.general.DefaultPieDataset<String> ds = new org.jfree.data.general.DefaultPieDataset<>();
        Color[] sevColors = {UITheme.SUCCESS, UITheme.WARNING, UITheme.ACCENT, UITheme.DANGER};
        String[] sevOrder = {"Ringan", "Sedang", "Berat", "Sangat Berat"};
        if (severities.isEmpty()) {
            ds.setValue("Belum ada data", 1);
        } else {
            for (Object[] row : severities)
                ds.setValue(row[0].toString(), (int) row[1]);
        }
        org.jfree.chart.JFreeChart chart = org.jfree.chart.ChartFactory.createPieChart(
                null, ds, true, true, false);
        org.jfree.chart.plot.PiePlot<?> plot = (org.jfree.chart.plot.PiePlot<?>) chart.getPlot();
        chart.setBackgroundPaint(UITheme.SURFACE);
        plot.setBackgroundPaint(UITheme.SURFACE);
        plot.setOutlineVisible(false);
        plot.setShadowPaint(null);
        plot.setLabelGenerator(new org.jfree.chart.labels.StandardPieSectionLabelGenerator("{0}: {1}"));
        for (int i = 0; i < sevOrder.length; i++) {
            try { plot.setSectionPaint(sevOrder[i], sevColors[i]); } catch (Exception ignored) {}
        }
        severityChartPanel.setChart(chart);
    }

    private static JLabel statValue(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 28));
        lbl.setForeground(UITheme.TEXT_PRIMARY);
        return lbl;
    }
}
