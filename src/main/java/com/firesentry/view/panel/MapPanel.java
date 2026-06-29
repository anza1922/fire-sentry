package com.firesentry.view.panel;

import com.firesentry.model.FireReport;
import com.firesentry.view.theme.UITheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.net.URI;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Panel peta lokasi kebakaran menggunakan OpenStreetMap via JEditorPane.
 *
 * Menampilkan tile map HTML dengan marker untuk setiap laporan yang memiliki koordinat GPS.
 * Saat tidak ada koneksi internet, tampilkan daftar fallback.
 */
public class MapPanel extends JPanel {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private List<FireReport> points = List.of();
    private final JPanel contentArea;
    private final JLabel countLabel;

    public MapPanel() {
        setLayout(new BorderLayout(0, 0));
        setBackground(UITheme.SURFACE);
        setBorder(UITheme.cardBorder());

        // ── Header ─────────────────────────────────────────────────────────
        JPanel header = new JPanel(new BorderLayout(0, 4));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 0, 12, 0));

        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        titleRow.setOpaque(false);
        JLabel icon = new JLabel("🗺️");
        icon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 20));
        JLabel title = new JLabel("Peta Lokasi Kejadian");
        title.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 16));
        title.setForeground(UITheme.TEXT_PRIMARY);
        titleRow.add(icon);
        titleRow.add(title);

        countLabel = new JLabel("Belum ada data koordinat GPS");
        countLabel.setFont(UITheme.FONT_SMALL);
        countLabel.setForeground(UITheme.TEXT_SECONDARY);

        header.add(titleRow, BorderLayout.NORTH);
        header.add(countLabel, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        // ── Content area ────────────────────────────────────────────────────
        contentArea = new JPanel(new BorderLayout());
        contentArea.setOpaque(false);
        add(contentArea, BorderLayout.CENTER);

        // ── Legend ──────────────────────────────────────────────────────────
        add(buildLegend(), BorderLayout.SOUTH);

        showEmpty();
    }

    /** Dipanggil dari RiskAnalysisPanel setiap kali data diperbarui. */
    public void setReports(List<FireReport> reports) {
        this.points = reports != null ? reports : List.of();
        contentArea.removeAll();

        long withCoords = points.stream()
                .filter(r -> r.getLatitude() != null && r.getLongitude() != null)
                .count();

        if (withCoords == 0) {
            countLabel.setText("Belum ada laporan dengan koordinat GPS");
            showEmpty();
        } else {
            countLabel.setText("📍 " + withCoords + " lokasi terdeteksi");
            countLabel.setForeground(UITheme.SUCCESS);
            showMap();
        }
        contentArea.revalidate();
        contentArea.repaint();
    }

    // ── Map rendering ──────────────────────────────────────────────────────

    private void showMap() {
        // Gunakan JTabbedPane: tab 1 = map HTML, tab 2 = daftar teks
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UITheme.FONT_SMALL);
        tabs.addTab("🌐 Peta Interaktif", buildMapTab());
        tabs.addTab("📋 Daftar Lokasi",   buildListTab());
        contentArea.add(tabs, BorderLayout.CENTER);
    }

    /**
     * Tab peta: HTML halaman dengan Leaflet.js + OpenStreetMap tiles.
     * Di-render via JEditorPane dengan HTMLEditorKit.
     * Memerlukan koneksi internet untuk load tiles dan Leaflet CDN.
     */
    private JPanel buildMapTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);

        // Hitung center peta dari rata-rata koordinat
        double avgLat = points.stream()
                .filter(r -> r.getLatitude() != null)
                .mapToDouble(FireReport::getLatitude).average().orElse(-6.2);
        double avgLng = points.stream()
                .filter(r -> r.getLongitude() != null)
                .mapToDouble(FireReport::getLongitude).average().orElse(106.8);

        // Bangun marker JS
        StringBuilder markers = new StringBuilder();
        int count = 0;
        for (FireReport r : points) {
            if (r.getLatitude() == null || r.getLongitude() == null) continue;
            if (++count > 200) break; // limit 200 marker

            String color = switch (r.getRiskLevel() != null ? r.getRiskLevel() : "") {
                case "SANGAT TINGGI" -> "#c62828";
                case "TINGGI"        -> "#ff6f00";
                case "SEDANG"        -> "#f57c00";
                default              -> "#2e7d32";
            };
            String date = r.getReportDate() != null ? r.getReportDate().format(DATE_FMT) : "-";
            String popup = String.format(
                    "<b>#%d — %s</b><br>%s<br>Penyebab: %s<br>Keparahan: %s<br>" +
                    "Skor Risiko: <b>%d (%s)</b><br>Status: %s",
                    r.getId(),
                    escHtml(r.getLocation()),
                    date,
                    escHtml(r.getFireCause()),
                    escHtml(r.getSeverityLevel()),
                    r.getRiskScore(), escHtml(r.getRiskLevel()),
                    escHtml(r.getStatus())
            );
            markers.append(String.format(
                    "L.circleMarker([%.6f, %.6f], {" +
                    "radius:9, color:'%s', fillColor:'%s', fillOpacity:0.85, weight:2" +
                    "}).bindPopup('%s').addTo(map);\n",
                    r.getLatitude(), r.getLongitude(),
                    color, color,
                    popup.replace("'", "\\'").replace("\n", "")
            ));
        }

        String html = buildLeafletHtml(avgLat, avgLng, markers.toString());

        // Tulis ke file temp agar JEditorPane bisa load
        JEditorPane mapView;
        try {
            java.io.File tmpFile = java.io.File.createTempFile("firesentry_map_", ".html");
            tmpFile.deleteOnExit();
            java.nio.file.Files.writeString(tmpFile.toPath(), html, java.nio.charset.StandardCharsets.UTF_8);

            mapView = new JEditorPane();
            mapView.setEditorKit(new javax.swing.text.html.HTMLEditorKit());
            mapView.setEditable(false);
            mapView.setPage(tmpFile.toURI().toURL());
        } catch (Exception e) {
            // Fallback jika HTML gagal — tampilkan pesan dengan link Google Maps
            mapView = new JEditorPane("text/html",
                    "<html><body style='font-family:sans-serif;padding:20px'>" +
                    "<p>Tidak dapat memuat peta. Buka secara manual:</p>" +
                    buildGoogleMapsLinks() +
                    "</body></html>");
            mapView.setEditable(false);
        }

        JScrollPane scroll = new JScrollPane(mapView);
        scroll.setBorder(new javax.swing.border.LineBorder(UITheme.BORDER));
        panel.add(scroll, BorderLayout.CENTER);

        // Info bar
        JPanel infoBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        infoBar.setOpaque(false);
        JLabel info = new JLabel("💡 Klik marker untuk detail laporan. Memerlukan koneksi internet untuk load peta.");
        info.setFont(UITheme.FONT_SMALL);
        info.setForeground(UITheme.TEXT_SECONDARY);
        infoBar.add(info);

        JButton refreshBtn = new JButton("↺ Reload Peta");
        refreshBtn.setFont(UITheme.FONT_SMALL);
        refreshBtn.setForeground(UITheme.PRIMARY);
        refreshBtn.setBorderPainted(false);
        refreshBtn.setContentAreaFilled(false);
        refreshBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        final JEditorPane finalMapView = mapView;
        refreshBtn.addActionListener(e -> {
            try { finalMapView.setPage(finalMapView.getPage()); }
            catch (Exception ex) { /* ignore */ }
        });
        infoBar.add(refreshBtn);
        panel.add(infoBar, BorderLayout.SOUTH);

        return panel;
    }

    /** Tab daftar teks — fallback dan juga ringkasan yang dapat di-scroll. */
    private JScrollPane buildListTab() {
        JPanel listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setBackground(UITheme.SURFACE);
        listPanel.setBorder(new EmptyBorder(8, 8, 8, 8));

        int displayNo = 0;
        int limit = Math.min(100, points.size());
        for (int i = 0; i < limit; i++) {
            FireReport r = points.get(i);
            if (r.getLatitude() == null || r.getLongitude() == null) continue;
            displayNo++;

            Color dotColor = switch (r.getRiskLevel() != null ? r.getRiskLevel() : "") {
                case "SANGAT TINGGI" -> UITheme.DANGER;
                case "TINGGI"        -> UITheme.ACCENT;
                case "SEDANG"        -> UITheme.WARNING;
                default              -> UITheme.SUCCESS;
            };

            JPanel item = new JPanel(new BorderLayout(8, 0));
            item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            item.setOpaque(false);
            item.setBorder(new EmptyBorder(4, 4, 4, 4));

            JLabel dot = new JLabel("⬤");
            dot.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 11));
            dot.setForeground(dotColor);

            String date = r.getReportDate() != null ? r.getReportDate().format(DATE_FMT) : "-";
            JLabel text = new JLabel(String.format("%d. %s  |  %s  |  Skor %d (%s)",
                    displayNo, r.getLocation(), date, r.getRiskScore(), r.getRiskLevel()));
            text.setFont(UITheme.FONT_SMALL);
            text.setForeground(UITheme.TEXT_PRIMARY);

            JButton mapsBtn = new JButton("Maps ↗");
            mapsBtn.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 10));
            mapsBtn.setForeground(UITheme.PRIMARY);
            mapsBtn.setBorderPainted(false);
            mapsBtn.setContentAreaFilled(false);
            mapsBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            String url = "https://www.google.com/maps?q=" + r.getLatitude() + "," + r.getLongitude();
            mapsBtn.addActionListener(e -> {
                try { Desktop.getDesktop().browse(URI.create(url)); }
                catch (Exception ex) { /* ignore */ }
            });

            item.add(dot, BorderLayout.WEST);
            item.add(text, BorderLayout.CENTER);
            item.add(mapsBtn, BorderLayout.EAST);
            listPanel.add(item);

            if (i < limit - 1) {
                JSeparator sep = new JSeparator();
                sep.setForeground(UITheme.BORDER);
                sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
                listPanel.add(sep);
            }
        }

        if (points.size() > limit) {
            JLabel more = new JLabel("  … dan " + (points.size() - limit) + " laporan lainnya.");
            more.setFont(UITheme.FONT_SMALL);
            more.setForeground(UITheme.TEXT_SECONDARY);
            more.setBorder(new EmptyBorder(8, 4, 0, 0));
            listPanel.add(more);
        }

        JScrollPane scroll = new JScrollPane(listPanel);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UITheme.SURFACE);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    private void showEmpty() {
        JPanel empty = new JPanel(new GridBagLayout());
        empty.setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0; gbc.gridy = 0; gbc.insets = new Insets(0, 0, 12, 0);

        JLabel icon = new JLabel("🗺️");
        icon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 48));
        empty.add(icon, gbc);

        gbc.gridy = 1;
        JLabel msg = new JLabel("Belum ada laporan dengan koordinat GPS");
        msg.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 14));
        msg.setForeground(UITheme.TEXT_PRIMARY);
        empty.add(msg, gbc);

        gbc.gridy = 2; gbc.insets = new Insets(4, 0, 0, 0);
        JLabel hint = new JLabel("Isi lokasi lalu klik \"Cari GPS\" saat membuat laporan");
        hint.setFont(UITheme.FONT_SUBHEADING);
        hint.setForeground(UITheme.TEXT_SECONDARY);
        empty.add(hint, gbc);

        contentArea.add(empty, BorderLayout.CENTER);
    }

    // ── HTML builder ──────────────────────────────────────────────────────

    private String buildLeafletHtml(double lat, double lng, String markersJs) {
        return "<!DOCTYPE html><html><head><meta charset='UTF-8'>" +
               "<link rel='stylesheet' href='https://unpkg.com/leaflet@1.9.4/dist/leaflet.css'/>" +
               "<script src='https://unpkg.com/leaflet@1.9.4/dist/leaflet.js'></script>" +
               "<style>html,body,#map{margin:0;padding:0;width:100%;height:100%;}</style>" +
               "</head><body>" +
               "<div id='map'></div>" +
               "<script>" +
               "var map = L.map('map').setView([" + lat + "," + lng + "], 10);" +
               "L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png',{" +
               "attribution:'© <a href=\"https://www.openstreetmap.org/copyright\">OpenStreetMap</a>'," +
               "maxZoom:19}).addTo(map);" +
               markersJs +
               "</script></body></html>";
    }

    private String buildGoogleMapsLinks() {
        StringBuilder sb = new StringBuilder("<ul>");
        int limit = Math.min(10, points.size());
        for (int i = 0; i < limit; i++) {
            FireReport r = points.get(i);
            if (r.getLatitude() == null) continue;
            sb.append(String.format(
                "<li><a href='https://maps.google.com/?q=%.6f,%.6f'>%s</a></li>",
                r.getLatitude(), r.getLongitude(), escHtml(r.getLocation())));
        }
        return sb.append("</ul>").toString();
    }

    private String escHtml(String s) {
        if (s == null) return "-";
        return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("'","&#39;");
    }

    // ── Legend ────────────────────────────────────────────────────────────

    private JPanel buildLegend() {
        JPanel legend = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 6));
        legend.setBackground(new Color(248, 249, 250));
        legend.setBorder(new javax.swing.border.MatteBorder(1, 0, 0, 0, UITheme.BORDER));

        String[][] items = {
            {"⬤ RENDAH",        "#2e7d32"},
            {"⬤ SEDANG",        "#f57c00"},
            {"⬤ TINGGI",        "#ff6f00"},
            {"⬤ SANGAT TINGGI", "#c62828"}
        };
        for (String[] item : items) {
            JLabel lbl = new JLabel(item[0]);
            lbl.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 11));
            lbl.setForeground(Color.decode(item[1]));
            legend.add(lbl);
        }
        return legend;
    }
}
