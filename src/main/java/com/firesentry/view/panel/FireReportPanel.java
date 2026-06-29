package com.firesentry.view.panel;

import com.firesentry.dao.FireReportDAO;
import com.firesentry.model.FireReport;
import com.firesentry.model.Permission;
import com.firesentry.model.ReportFilter;
import com.firesentry.model.ReportStatus;
import com.firesentry.model.User;
import com.firesentry.service.AuditService;
import com.firesentry.service.ExportService;
import com.firesentry.service.GeocodingService;
import com.firesentry.service.ImportService;
import com.firesentry.service.PhotoStorageService;
import com.firesentry.service.RiskCalculator;
import com.firesentry.view.ToastNotification;
import com.firesentry.view.theme.UITheme;
import com.firesentry.util.I18n;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.Dialog;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class FireReportPanel extends JPanel {

    private static final Logger log = LoggerFactory.getLogger(FireReportPanel.class);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final FireReportDAO reportDAO = new FireReportDAO();
    private final ExportService exportService = new ExportService();
    private final PhotoStorageService photoStorage = new PhotoStorageService();
    private final GeocodingService geocodingService = new GeocodingService();
    private final AuditService auditService;
    private final User currentUser;

    private final JTextField locationField = new JTextField(18);
    private final JTextField causeField = new JTextField(18);
    private final JComboBox<String> severityCombo = new JComboBox<>(new String[]{"Ringan", "Sedang", "Berat", "Sangat Berat"});
    private final JTextField lossField = new JTextField(18);
    private final JTextArea descriptionArea = new JTextArea(4, 18);
    private final JTextField latitudeField = new JTextField(18);
    private final JTextField longitudeField = new JTextField(18);
    private final JLabel photoLabel = new JLabel(I18n.get("report.photo_none"));

    private final JTextField searchField = new JTextField(14);
    private final JComboBox<String> riskFilterCombo = new JComboBox<>(
            new String[]{"Semua", "RENDAH", "SEDANG", "TINGGI", "SANGAT TINGGI"});
    private final JComboBox<String> statusFilterCombo = new JComboBox<>(
            new String[]{"Semua", ReportStatus.BARU, ReportStatus.DIPROSES, ReportStatus.SELESAI});
    private final JComboBox<String> statusUpdateCombo = new JComboBox<>(ReportStatus.WORKFLOW);
    private final JTextField dateFromField = new JTextField(10);
    private final JTextField dateToField = new JTextField(10);

    private Integer editingReportId = null;
    private JLabel formTitleLabel;
    private JButton submitButton;
    private JButton cancelEditButton;

    private static final int PAGE_SIZE = 20;
    private int currentPage = 0;
    private int totalPages = 1;
    private JLabel pageLabel;
    private JButton prevBtn;
    private JButton nextBtn;

    private Path selectedPhotoPath;
    private final List<FireReport> loadedReports = new ArrayList<>();

    private final DefaultTableModel tableModel;
    private final JTable table;

    public FireReportPanel(User currentUser, AuditService auditService) {
        this.currentUser = currentUser;
        this.auditService = auditService;

        setLayout(new BorderLayout(0, 12));
        setBackground(UITheme.BACKGROUND);
        setBorder(new EmptyBorder(24, 28, 24, 28));

        String subtitle = currentUser.isAdmin()
                ? "Kelola semua laporan kebakaran"
                : "Buat laporan kejadian kebakaran baru";
        add(UITheme.createPageHeader("Data Laporan Kebakaran", subtitle), BorderLayout.NORTH);

        boolean isAdmin = currentUser.isAdmin();
        tableModel = new DefaultTableModel(new Object[]{"ID", "Lokasi", "Tanggal", "Pelapor",
                "Penyebab", "Keparahan", "Skor", "Level Risiko", "Status", "GPS", "Foto"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        table = new JTable(tableModel);
        UITheme.styleTable(table);
        int[] colWidths = {35, 140, 110, 95, 170, 75, 45, 100, 65, 50, 50};
        for (int i = 0; i < colWidths.length; i++)
            table.getColumnModel().getColumn(i).setPreferredWidth(colWidths[i]);
        table.getColumnModel().getColumn(0).setMaxWidth(45);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.getColumnModel().getColumn(7).setCellRenderer(UITheme.createRiskLevelRenderer());
        table.getColumnModel().getColumn(8).setCellRenderer(UITheme.createStatusRenderer());
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) onRowSelected();
        });

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(UITheme.cardBorder());
        tableScroll.getViewport().setBackground(UITheme.SURFACE);

        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setOpaque(false);

        JScrollPane filterScroll = new JScrollPane(buildFilterPanel(),
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        filterScroll.setBorder(null);
        filterScroll.getViewport().setOpaque(false);
        filterScroll.setOpaque(false);
        filterScroll.setPreferredSize(new Dimension(0, 80));

        center.add(filterScroll, BorderLayout.NORTH);

        JPanel tableArea = new JPanel(new BorderLayout());
        tableArea.setOpaque(false);
        tableArea.add(tableScroll, BorderLayout.CENTER);

        if (!isAdmin) {
            JButton newReportBtn = UITheme.createPrimaryButton("+ Buat Laporan Baru");
            newReportBtn.addActionListener(e -> openNewReportDialog());
            JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
            btnPanel.setOpaque(false);
            btnPanel.add(newReportBtn);
            tableArea.add(btnPanel, BorderLayout.NORTH);
        }

        center.add(tableArea, BorderLayout.CENTER);

        JPanel southPanel = new JPanel(new BorderLayout(0, 6));
        southPanel.setOpaque(false);
        southPanel.add(buildActionPanel(), BorderLayout.NORTH);
        southPanel.add(buildPaginationPanel(), BorderLayout.SOUTH);
        center.add(southPanel, BorderLayout.SOUTH);

        add(center, BorderLayout.CENTER);

        // Keyboard shortcuts
        InputMap im = getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getActionMap();

        im.put(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ENTER, java.awt.event.InputEvent.CTRL_DOWN_MASK), "submit");
        am.put("submit", new AbstractAction() { @Override public void actionPerformed(java.awt.event.ActionEvent e) { handleSubmit(); } });

        im.put(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_F, java.awt.event.InputEvent.CTRL_DOWN_MASK), "focusSearch");
        am.put("focusSearch", new AbstractAction() { @Override public void actionPerformed(java.awt.event.ActionEvent e) { searchField.requestFocus(); } });

        new javax.swing.SwingWorker<Void,Void>(){@Override protected Void doInBackground(){try{loadReports();}catch(Exception e){} return null;}}.execute();
    }

    private JPanel buildFilterPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(0, 0, 4, 0));

        UITheme.styleTextField(searchField);
        searchField.setPreferredSize(new Dimension(200, 30));
        searchField.setMaximumSize(new Dimension(300, 30));
        UITheme.styleComboBox(riskFilterCombo);
        UITheme.styleComboBox(statusFilterCombo);
        riskFilterCombo.addActionListener(e -> { currentPage = 0; loadReports(); });
        statusFilterCombo.addActionListener(e -> { currentPage = 0; loadReports(); });

        UITheme.styleTextField(dateFromField);
        UITheme.styleTextField(dateToField);
        dateFromField.setToolTipText("dd/MM/yyyy");
        dateToField.setToolTipText("dd/MM/yyyy");
        dateFromField.setPreferredSize(new Dimension(120, 30));
        dateToField.setPreferredSize(new Dimension(120, 30));

        JButton filterBtn = UITheme.createSecondaryButton(I18n.get("report.filter"));
        filterBtn.addActionListener(e -> { currentPage = 0; loadReports(); });
        JButton resetBtn = UITheme.createSecondaryButton(I18n.get("report.reset"));
        resetBtn.addActionListener(e -> {
            searchField.setText(""); riskFilterCombo.setSelectedIndex(0);
            statusFilterCombo.setSelectedIndex(0); dateFromField.setText("");
            dateToField.setText(""); currentPage = 0; loadReports();
        });

        searchField.addActionListener(e -> { currentPage = 0; loadReports(); });

        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        row1.setOpaque(false);
        row1.add(new JLabel("Cari:")); row1.add(searchField);
        row1.add(new JLabel("Risiko:")); row1.add(riskFilterCombo);
        row1.add(new JLabel("Status:")); row1.add(statusFilterCombo);
        panel.add(row1);

        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        row2.setOpaque(false);
        row2.add(new JLabel("Dari:")); row2.add(dateFromField);
        row2.add(new JLabel("s/d:")); row2.add(dateToField);
        row2.add(filterBtn); row2.add(resetBtn);
        panel.add(row2);

        if (currentUser.can(Permission.EXPORT_DATA)) {
            JPanel exportRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
            exportRow.setOpaque(false);
            JButton csvBtn = UITheme.createSecondaryButton("Export CSV");
            csvBtn.addActionListener(e -> handleExportCsv());
            JButton xlsxBtn = UITheme.createSecondaryButton("Export Excel");
            xlsxBtn.addActionListener(e -> handleExportXlsx());
            JButton pdfBtn = UITheme.createSecondaryButton("Export PDF");
            pdfBtn.addActionListener(e -> handleExportPdf());
            JButton htmlBtn = UITheme.createSecondaryButton("Export HTML");
            htmlBtn.setToolTipText("Export ke HTML (buka di browser, bisa Ctrl+P → Save as PDF)");
            htmlBtn.addActionListener(e -> handleExportHtml());
            exportRow.add(csvBtn);
            exportRow.add(xlsxBtn);
            exportRow.add(pdfBtn);
            exportRow.add(htmlBtn);
            panel.add(exportRow);
        }

        if (currentUser.can(Permission.VIEW_ALL_REPORTS)) {
            JButton importBtn = UITheme.createSecondaryButton("Import CSV");
            importBtn.addActionListener(e -> handleImport());
            panel.add(importBtn);
        }
        JButton geoBtn = UITheme.createSecondaryButton("Cari GPS");
        geoBtn.setToolTipText("Cari koordinat GPS dari lokasi yang diisi");
        geoBtn.addActionListener(e -> handleGeocode());
        panel.add(geoBtn);

        return panel;
    }

    private JPanel buildActionPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        panel.setOpaque(false);

        UITheme.styleComboBox(statusUpdateCombo);
        JButton updateStatusBtn = UITheme.createPrimaryButton(I18n.get("report.status_update"));
        updateStatusBtn.addActionListener(e -> handleUpdateStatus());
        panel.add(new JLabel(I18n.get("report.status_label")));
        panel.add(statusUpdateCombo); panel.add(updateStatusBtn);
        JButton viewPhotoBtn = UITheme.createSecondaryButton(I18n.get("report.view_photo"));
        viewPhotoBtn.addActionListener(e -> handleViewPhoto());
        panel.add(viewPhotoBtn);
        JButton openMapsBtn = UITheme.createSecondaryButton(I18n.get("report.open_maps"));
        openMapsBtn.addActionListener(e -> handleOpenMaps());
        panel.add(openMapsBtn);

        if (!currentUser.can(Permission.UPDATE_REPORT_STATUS)) {
            updateStatusBtn.setEnabled(false);
            statusUpdateCombo.setEnabled(false);
        }
        if (currentUser.can(Permission.DELETE_REPORT)) {
            JButton deleteBtn = UITheme.createSecondaryButton(I18n.get("report.delete"));
            deleteBtn.setForeground(UITheme.DANGER);
            deleteBtn.addActionListener(e -> handleDelete());
            panel.add(deleteBtn);
        }
        if (currentUser.can(Permission.EDIT_OWN_REPORT)) {
            JButton editBtn = UITheme.createSecondaryButton(I18n.get("report.edit"));
            editBtn.addActionListener(e -> handleEditSelected());
            panel.add(editBtn);
        }
        return panel;
    }

    private JPanel buildPaginationPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        panel.setOpaque(false);
        prevBtn = UITheme.createSecondaryButton("\u2190 Sebelumnya");
        nextBtn = UITheme.createSecondaryButton("Berikutnya \u2192");
        pageLabel = new JLabel("Halaman 1 / 1");
        pageLabel.setFont(UITheme.FONT_SMALL);
        pageLabel.setForeground(UITheme.TEXT_SECONDARY);
        prevBtn.addActionListener(e -> { if (currentPage > 0) { currentPage--; loadReports(); } });
        nextBtn.addActionListener(e -> { if (currentPage < totalPages - 1) { currentPage++; loadReports(); } });
        panel.add(prevBtn); panel.add(pageLabel); panel.add(nextBtn);
        return panel;
    }
    private JScrollPane buildScrollableFormPanel() {
        JPanel form = buildFormPanel();
        JScrollPane scroll = new JScrollPane(form,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UITheme.SURFACE);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setPreferredSize(new Dimension(320, 0));
        return scroll;
    }

    private JPanel buildFormPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(UITheme.SURFACE);
        panel.setBorder(UITheme.cardBorder());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(2, 0, 8, 0);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTH;
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        int row = 0;

        formTitleLabel = new JLabel("Form Laporan Baru");
        formTitleLabel.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 15));
        formTitleLabel.setForeground(UITheme.TEXT_PRIMARY);
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 12, 0);
        panel.add(formTitleLabel, gbc);
        gbc.insets = new Insets(2, 0, 8, 0);

        row = addField(panel, gbc, row, "Lokasi Kejadian", locationField);
        row = addField(panel, gbc, row, "Penyebab Kebakaran", causeField);
        row = addCombo(panel, gbc, row, "Tingkat Keparahan", severityCombo);
        row = addField(panel, gbc, row, "Estimasi Kerugian (Rp)", lossField);

        gbc.gridy = row++;
        gbc.insets = new Insets(2, 0, 4, 0);
        panel.add(createFieldLabel("Deskripsi Kejadian"), gbc);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        UITheme.styleTextArea(descriptionArea);
        JScrollPane descScroll = new JScrollPane(descriptionArea);
        descScroll.setBorder(UITheme.inputBorder());
        descScroll.setPreferredSize(new Dimension(200, 80));
        gbc.gridy = row++;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1.0;
        gbc.insets = new Insets(0, 0, 8, 0);
        panel.add(descScroll, gbc);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weighty = 0.0;
        gbc.insets = new Insets(2, 0, 8, 0);

        row = addField(panel, gbc, row, "Latitude (GPS)", latitudeField);
        row = addField(panel, gbc, row, "Longitude (GPS)", longitudeField);

        gbc.gridy = row++;
        panel.add(createFieldLabel("Foto Bukti"), gbc);
        photoLabel.setFont(UITheme.FONT_SMALL);
        photoLabel.setForeground(UITheme.TEXT_SECONDARY);
        photoLabel.setBorder(BorderFactory.createDashedBorder(UITheme.TEXT_SECONDARY, 2, 4));
        photoLabel.setHorizontalAlignment(SwingConstants.CENTER);
        photoLabel.setText("Seret foto ke sini atau klik Pilih Foto");
        photoLabel.setPreferredSize(new Dimension(200, 60));
        photoLabel.setTransferHandler(new TransferHandler() {
            @Override
            public boolean canImport(TransferSupport supp) {
                return supp.isDataFlavorSupported(java.awt.datatransfer.DataFlavor.javaFileListFlavor);
            }
            @Override
            public boolean importData(TransferSupport supp) {
                try {
                    var files = (java.util.List<java.io.File>) supp.getTransferable().getTransferData(
                            java.awt.datatransfer.DataFlavor.javaFileListFlavor);
                    if (files.isEmpty()) return false;
                    java.io.File f = files.get(0);
                    String name = f.getName().toLowerCase();
                    if (!name.endsWith(".jpg") && !name.endsWith(".jpeg") && !name.endsWith(".png")) {
                        JOptionPane.showMessageDialog(FireReportPanel.this, "Hanya file gambar (.jpg, .png) yang didukung.", "Format tidak didukung", JOptionPane.WARNING_MESSAGE);
                        return false;
                    }
                    selectedPhotoPath = f.toPath();
                    photoLabel.setText(f.getName());
                    return true;
                } catch (Exception ex) {
                    return false;
                }
            }
        });
        gbc.gridy = row++;
        panel.add(photoLabel, gbc);

        JButton pickPhotoBtn = UITheme.createSecondaryButton("Pilih Foto...");
        pickPhotoBtn.addActionListener(e -> pickPhoto());
        gbc.gridy = row++;
        panel.add(pickPhotoBtn, gbc);

        JPanel buttonPanel = new JPanel(new GridLayout(1, 2, 8, 0));
        buttonPanel.setOpaque(false);
        submitButton = UITheme.createPrimaryButton("Hitung Risiko & Simpan");
        submitButton.addActionListener(e -> handleSubmit());
        cancelEditButton = UITheme.createSecondaryButton("Batal Edit");
        cancelEditButton.setForeground(UITheme.TEXT_SECONDARY);
        cancelEditButton.addActionListener(e -> cancelEdit());
        buttonPanel.add(submitButton);
        buttonPanel.add(cancelEditButton);

        locationField.addActionListener(e -> handleSubmit());
        lossField.addActionListener(e -> handleSubmit());

        gbc.gridy = row++;
        gbc.insets = new Insets(8, 0, 4, 0);
        panel.add(buttonPanel, gbc);
        gbc.gridy = row;
        gbc.insets = new Insets(0, 0, 0, 0);
        cancelEditButton.setVisible(false);
        panel.add(cancelEditButton, gbc);
        return panel;
    }

    private int addField(JPanel panel, GridBagConstraints gbc, int row, String label, JTextField field) {
        gbc.gridy = row++; panel.add(createFieldLabel(label), gbc);
        UITheme.styleTextField(field);
        gbc.gridy = row++; panel.add(field, gbc);
        return row;
    }

    private int addCombo(JPanel panel, GridBagConstraints gbc, int row, String label, JComboBox<?> combo) {
        gbc.gridy = row++; panel.add(createFieldLabel(label), gbc);
        UITheme.styleComboBox(combo);
        gbc.gridy = row++; panel.add(combo, gbc);
        return row;
    }

    private int addTextArea(JPanel panel, GridBagConstraints gbc, int row, String label, JTextArea area) {
        gbc.gridy = row++; panel.add(createFieldLabel(label), gbc);
        area.setLineWrap(true); area.setWrapStyleWord(true);
        UITheme.styleTextArea(area);
        JScrollPane sp = new JScrollPane(area);
        sp.setBorder(UITheme.inputBorder());
        gbc.gridy = row++; panel.add(sp, gbc);
        return row;
    }

    private void pickPhoto() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                "Gambar (*.jpg, *.png)", "jpg", "jpeg", "png"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            selectedPhotoPath = chooser.getSelectedFile().toPath();
            photoLabel.setText(selectedPhotoPath.getFileName().toString());
        }
    }

    private void handleSubmit() {
        String location = locationField.getText().trim();
        String cause = causeField.getText().trim();
        String severity = (String) severityCombo.getSelectedItem();
        String lossText = lossField.getText().trim().replace(".", "").replace(",", "");
        String description = descriptionArea.getText().trim();

        if (location.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Lokasi kejadian wajib diisi.", "Input tidak lengkap", JOptionPane.WARNING_MESSAGE);
            return;
        }
        BigDecimal estimatedLoss;
        try {
            estimatedLoss = lossText.isEmpty() ? BigDecimal.ZERO : new BigDecimal(lossText);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Estimasi kerugian harus berupa angka.", "Input tidak valid", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Double lat = parseCoord(latitudeField.getText());
        Double lng = parseCoord(longitudeField.getText());
        if ((lat == null) ^ (lng == null)) {
            JOptionPane.showMessageDialog(this, "Isi latitude dan longitude bersamaan.", "Input tidak valid", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            int frequency = reportDAO.countReportsByLocation(location);
            int score = RiskCalculator.calculateScore(severity, estimatedLoss, frequency);
            String riskLevel = RiskCalculator.getRiskLevel(score);

            if (editingReportId != null) {
                FireReport report = new FireReport();
                report.setId(editingReportId);
                report.setLocation(location); report.setFireCause(cause);
                report.setSeverityLevel(severity); report.setEstimatedLoss(estimatedLoss);
                report.setDescription(description); report.setRiskScore(score);
                report.setRiskLevel(riskLevel); report.setLatitude(lat); report.setLongitude(lng);
                reportDAO.updateReport(report);
                if (selectedPhotoPath != null) {
                    String saved = photoStorage.savePhoto(selectedPhotoPath, editingReportId);
                    reportDAO.updatePhotoPath(editingReportId, saved);
                }
                auditService.log(currentUser, "EDIT_LAPORAN", "FIRE_REPORT", editingReportId, location);
                JOptionPane.showMessageDialog(this, "Laporan #" + editingReportId + " berhasil diperbarui.\nSkor Risiko: " + score + " (" + riskLevel + ")", "Berhasil", JOptionPane.INFORMATION_MESSAGE);
                cancelEdit();
            } else {
                FireReport report = new FireReport();
                report.setLocation(location); report.setReportDate(LocalDateTime.now());
                report.setReporterId(currentUser.getId()); report.setFireCause(cause);
                report.setSeverityLevel(severity); report.setEstimatedLoss(estimatedLoss);
                report.setDescription(description); report.setRiskScore(score);
                report.setRiskLevel(riskLevel); report.setStatus(ReportStatus.BARU);
                report.setLatitude(lat); report.setLongitude(lng);
                int reportId = reportDAO.addReport(report);
                report.setId(reportId);
                report.setReporterName(currentUser.getFullName());
                if (selectedPhotoPath != null) {
                    String saved = photoStorage.savePhoto(selectedPhotoPath, reportId);
                    reportDAO.updatePhotoPath(reportId, saved);
                    report.setPhotoPath(saved);
                }
                auditService.log(currentUser, "TAMBAH_LAPORAN", "FIRE_REPORT", reportId, location);

                // Kirim notifikasi REALTIME — langsung saat laporan tersimpan
                com.firesentry.config.AppContext.getNotification().notifyNewReport(report);

                JOptionPane.showMessageDialog(this,
                        "Laporan tersimpan.\nSkor Risiko: " + score + " (" + riskLevel + ")",
                        "Berhasil", JOptionPane.INFORMATION_MESSAGE);
                clearForm();
            }
            loadReports();
        } catch (SQLException | IOException ex) {
            JOptionPane.showMessageDialog(this, "Gagal menyimpan laporan:\n" + ex.getMessage(), "Kesalahan", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleUpdateStatus() {
        if (!currentUser.can(Permission.UPDATE_REPORT_STATUS)) {
            JOptionPane.showMessageDialog(this, "Anda tidak memiliki izin.", "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
            return;
        }
        FireReport selected = getSelectedReport();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Pilih laporan dari tabel terlebih dahulu.", "Belum ada yang dipilih", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            String newStatus = (String) statusUpdateCombo.getSelectedItem();
            reportDAO.updateStatus(selected.getId(), newStatus);
            auditService.log(currentUser, "UPDATE_STATUS", "FIRE_REPORT", selected.getId(), selected.getStatus() + " -> " + newStatus);
            loadReports();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Gagal update status:\n" + ex.getMessage(), "Kesalahan Database", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleViewPhoto() {
        FireReport selected = getSelectedReport();
        if (selected == null || selected.getPhotoPath() == null || selected.getPhotoPath().isBlank()) {
            JOptionPane.showMessageDialog(this, "Tidak ada foto.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try { Desktop.getDesktop().open(photoStorage.resolvePhoto(selected.getPhotoPath()).toFile()); }
        catch (Exception ex) { JOptionPane.showMessageDialog(this, "Gagal membuka foto.", "Kesalahan", JOptionPane.ERROR_MESSAGE); }
    }

    private void handleOpenMaps() {
        FireReport selected = getSelectedReport();
        if (selected == null || selected.getLatitude() == null || selected.getLongitude() == null) {
            JOptionPane.showMessageDialog(this, "Tidak ada koordinat GPS.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try {
            Desktop.getDesktop().browse(URI.create("https://www.google.com/maps?q=" + selected.getLatitude() + "," + selected.getLongitude()));
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal membuka maps.", "Kesalahan", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleGeocode() {
        String location = locationField.getText().trim();
        if (location.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Isi lokasi terlebih dahulu.", "Input tidak lengkap", JOptionPane.WARNING_MESSAGE);
            return;
        }
        GeocodingService.GeoResult result = geocodingService.geocode(location);
        if (result == null) {
            JOptionPane.showMessageDialog(this, I18n.get("report.gps_notfound"), "Geocoding Gagal", JOptionPane.WARNING_MESSAGE);
            return;
        }
        latitudeField.setText(String.format("%.6f", result.latitude));
        longitudeField.setText(String.format("%.6f", result.longitude));
        JOptionPane.showMessageDialog(this, I18n.get("report.gps_found", result.latitude, result.longitude, result.displayName), "Berhasil", JOptionPane.INFORMATION_MESSAGE);
    }

    private void handleExportCsv()  { showExportDialog("CSV");   }
    private void handleExportPdf()  { showExportDialog("PDF");   }
    private void handleExportXlsx() { showExportDialog("Excel"); }
    private void handleExportHtml() { showExportDialog("HTML");  }

    /**
     * Dialog filter export — pilih rentang tanggal, risk level, status
     * sebelum data diekspor. Pre-fill dari filter tabel yang aktif.
     */
    private void showExportDialog(String format) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Export " + format + " — Filter Data", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(420, 380);
        dialog.setLocationRelativeTo(this);
        dialog.setResizable(false);

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(UITheme.SURFACE);
        panel.setBorder(new EmptyBorder(20, 24, 20, 24));

        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        g.gridx = 0;
        g.insets = new Insets(0, 0, 10, 0);

        JLabel title = new JLabel("Export " + format + " — Pilih Rentang Data");
        title.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 15));
        title.setForeground(UITheme.TEXT_PRIMARY);
        g.gridy = 0; g.insets = new Insets(0, 0, 18, 0);
        panel.add(title, g);
        g.insets = new Insets(0, 0, 8, 0);

        // Tanggal dari
        JTextField fromField = new JTextField(dateFromField.getText().isEmpty() ? "" : dateFromField.getText(), 12);
        UITheme.styleTextField(fromField);
        fromField.setToolTipText("dd/MM/yyyy — kosongkan untuk semua");
        g.gridy = 1; panel.add(fieldLabel("Dari Tanggal (opsional, dd/MM/yyyy):"), g);
        g.gridy = 2; panel.add(fromField, g);

        // Tanggal sampai
        JTextField toField = new JTextField(dateToField.getText().isEmpty() ? "" : dateToField.getText(), 12);
        UITheme.styleTextField(toField);
        toField.setToolTipText("dd/MM/yyyy — kosongkan untuk semua");
        g.gridy = 3; panel.add(fieldLabel("Sampai Tanggal (opsional, dd/MM/yyyy):"), g);
        g.gridy = 4; panel.add(toField, g);

        // Risk level
        String[] riskOpts = {"Semua", "RENDAH", "SEDANG", "TINGGI", "SANGAT TINGGI"};
        JComboBox<String> riskBox = new JComboBox<>(riskOpts);
        UITheme.styleComboBox(riskBox);
        riskBox.setSelectedItem(riskFilterCombo.getSelectedItem());
        g.gridy = 5; panel.add(fieldLabel("Level Risiko:"), g);
        g.gridy = 6; panel.add(riskBox, g);

        // Status
        String[] statusOpts = {"Semua", ReportStatus.BARU, ReportStatus.DIPROSES, ReportStatus.SELESAI};
        JComboBox<String> statusBox = new JComboBox<>(statusOpts);
        UITheme.styleComboBox(statusBox);
        statusBox.setSelectedItem(statusFilterCombo.getSelectedItem());
        g.gridy = 7; panel.add(fieldLabel("Status:"), g);
        g.gridy = 8; panel.add(statusBox, g);

        // Info count
        JLabel countLbl = new JLabel(" ");
        countLbl.setFont(UITheme.FONT_SMALL);
        countLbl.setForeground(UITheme.TEXT_SECONDARY);
        g.gridy = 9; g.insets = new Insets(4, 0, 12, 0);
        panel.add(countLbl, g);
        g.insets = new Insets(0, 0, 8, 0);

        // Tombol Preview count
        JButton previewBtn = UITheme.createSecondaryButton("Hitung Data");
        previewBtn.addActionListener(ev -> {
            try {
                ReportFilter f = buildExportFilter(fromField, toField, riskBox, statusBox);
                int count = reportDAO.countReports(f);
                countLbl.setText("→ " + count + " laporan akan diekspor");
                countLbl.setForeground(count > 0 ? UITheme.SUCCESS : UITheme.WARNING);
            } catch (Exception ex) {
                countLbl.setText("Error: " + ex.getMessage());
                countLbl.setForeground(UITheme.DANGER);
            }
        });

        // Tombol Export
        JButton exportBtn = UITheme.createPrimaryButton("Export " + format);
        exportBtn.addActionListener(ev -> {
            try {
                ReportFilter f = buildExportFilter(fromField, toField, riskBox, statusBox);
                List<FireReport> data = reportDAO.searchReports(f);
                if (data.isEmpty()) {
                    JOptionPane.showMessageDialog(dialog,
                            "Tidak ada data yang sesuai filter.", "Data Kosong",
                            JOptionPane.WARNING_MESSAGE);
                    return;
                }
                dialog.dispose();
                Path file = switch (format) {
                    case "CSV"   -> exportService.exportCsv(data, Path.of("exports"));
                    case "PDF"   -> exportService.exportPdf(data, Path.of("exports"));
                    case "Excel" -> exportService.exportXlsx(data, Path.of("exports"));
                    case "HTML"  -> exportService.exportHtml(data, Path.of("exports"));
                    default      -> throw new IllegalArgumentException("Format tidak dikenal: " + format);
                };
                auditService.log(currentUser, "EXPORT_" + format.toUpperCase(),
                        "FIRE_REPORT", null, data.size() + " laporan → " + file);
                if ("HTML".equals(format)) {
                    Desktop.getDesktop().browse(file.toUri());
                } else {
                    Desktop.getDesktop().open(file.getParent().toFile());
                }
                ToastNotification.show(
                        "Export " + format + " selesai",
                        data.size() + " laporan disimpan ke exports/",
                        ToastNotification.Type.SUCCESS);
            } catch (Exception ex) {
                log.error("Export {} gagal", format, ex);
                JOptionPane.showMessageDialog(dialog,
                        "Export gagal:\n" + ex.getMessage(), "Kesalahan", JOptionPane.ERROR_MESSAGE);
            }
        });

        JButton cancelBtn = UITheme.createSecondaryButton("Batal");
        cancelBtn.addActionListener(ev -> dialog.dispose());

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnRow.setOpaque(false);
        btnRow.add(previewBtn);
        btnRow.add(cancelBtn);
        btnRow.add(exportBtn);

        g.gridy = 10; g.insets = new Insets(8, 0, 0, 0);
        panel.add(btnRow, g);

        dialog.add(panel);
        dialog.setVisible(true);
    }

    private ReportFilter buildExportFilter(JTextField fromField, JTextField toField,
                                            JComboBox<String> riskBox, JComboBox<String> statusBox) {
        ReportFilter f = new ReportFilter();
        java.time.LocalDate from = parseDate(fromField.getText());
        java.time.LocalDate to   = parseDate(toField.getText());
        if (from != null) f.setDateFrom(from);
        if (to   != null) f.setDateTo(to);
        f.setRiskLevel((String) riskBox.getSelectedItem());
        f.setStatus((String) statusBox.getSelectedItem());
        if (!currentUser.can(Permission.VIEW_ALL_REPORTS))
            f.setReporterId(currentUser.getId());
        return f;
    }

    private JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 12));
        l.setForeground(UITheme.TEXT_SECONDARY);
        return l;
    }

    private void onRowSelected() {
        FireReport selected = getSelectedReport();
        if (selected != null && selected.getStatus() != null)
            statusUpdateCombo.setSelectedItem(selected.getStatus());
    }

    private FireReport getSelectedReport() {
        int row = table.getSelectedRow();
        return (row < 0 || row >= loadedReports.size()) ? null : loadedReports.get(row);
    }

    private void loadReports() {
        // Ambil filter di EDT sebelum masuk background thread
        final ReportFilter filter = new ReportFilter();
        filter.setKeyword(searchField.getText());
        filter.setRiskLevel((String) riskFilterCombo.getSelectedItem());
        filter.setStatus((String) statusFilterCombo.getSelectedItem());
        java.time.LocalDate dateFrom = parseDate(dateFromField.getText());
        java.time.LocalDate dateTo   = parseDate(dateToField.getText());
        if (dateFrom != null) filter.setDateFrom(dateFrom);
        if (dateTo   != null) filter.setDateTo(dateTo);
        if (!currentUser.can(Permission.VIEW_ALL_REPORTS))
            filter.setReporterId(currentUser.getId());
        final int page = currentPage;

        new javax.swing.SwingWorker<ReportPage, Void>() {
            @Override
            protected ReportPage doInBackground() throws Exception {
                ReportPage p = new ReportPage();
                p.total   = reportDAO.countReports(filter);
                p.reports = reportDAO.searchReportsPaged(filter, PAGE_SIZE, page * PAGE_SIZE);
                return p;
            }
            @Override
            protected void done() {
                try {
                    ReportPage p = get();
                    totalPages = Math.max(1, (int) Math.ceil((double) p.total / PAGE_SIZE));
                    if (currentPage >= totalPages) currentPage = totalPages - 1;
                    pageLabel.setText("Halaman " + (currentPage + 1) + " / " + totalPages + " (" + p.total + " laporan)");
                    prevBtn.setEnabled(currentPage > 0);
                    nextBtn.setEnabled(currentPage < totalPages - 1);
                    loadedReports.clear();
                    loadedReports.addAll(p.reports);
                    tableModel.setRowCount(0);
                    for (FireReport r : loadedReports) {
                        tableModel.addRow(new Object[]{r.getId(), r.getLocation(),
                                r.getReportDate() != null ? r.getReportDate().format(DATE_FORMAT) : "-",
                                r.getReporterName(), r.getFireCause(),
                                r.getSeverityLevel(), r.getRiskScore(), r.getRiskLevel(), r.getStatus(),
                                (r.getLatitude() != null && r.getLongitude() != null) ? "Ya" : "-",
                                r.getPhotoPath() != null && !r.getPhotoPath().isBlank() ? "Ya" : "-"});
                    }
                } catch (java.util.concurrent.ExecutionException ex) {
                    JOptionPane.showMessageDialog(FireReportPanel.this,
                            "Gagal memuat data:\n" + ex.getCause().getMessage(),
                            "Kesalahan Database", JOptionPane.ERROR_MESSAGE);
                } catch (Exception ex) { Thread.currentThread().interrupt(); }
            }
        }.execute();
    }

    private static class ReportPage {
        int total;
        java.util.List<FireReport> reports = java.util.List.of();
    }

    private java.time.LocalDate parseDate(String text) {
        if (text == null || text.isBlank() || text.equals("dd/MM/yyyy")) return null;
        try { return java.time.LocalDate.parse(text.trim(), java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")); }
        catch (Exception ex) { return null; }
    }

    private void handleDelete() {
        if (!currentUser.can(Permission.DELETE_REPORT)) return;
        FireReport selected = getSelectedReport();
        if (selected == null) return;
        int confirm = JOptionPane.showConfirmDialog(this, "Yakin ingin menghapus laporan #" + selected.getId() + "?",
                "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;
        try {
            reportDAO.deleteReport(selected.getId());
            auditService.log(currentUser, "HAPUS_LAPORAN", "FIRE_REPORT", selected.getId(), selected.getLocation());
            loadReports();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Gagal menghapus:\n" + ex.getMessage(), "Kesalahan", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleEditSelected() {
        FireReport selected = getSelectedReport();
        if (selected == null) return;
        if (!currentUser.isAdmin() && (selected.getReporterId() != currentUser.getId() || !"BARU".equals(selected.getStatus()))) {
            JOptionPane.showMessageDialog(this, "Tidak dapat mengedit laporan ini.", "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
            return;
        }
        editingReportId = selected.getId();
        locationField.setText(selected.getLocation());
        causeField.setText(selected.getFireCause());
        severityCombo.setSelectedItem(selected.getSeverityLevel());
        lossField.setText(selected.getEstimatedLoss() != null ? selected.getEstimatedLoss().toPlainString() : "0");
        descriptionArea.setText(selected.getDescription());
        latitudeField.setText(selected.getLatitude() != null ? String.valueOf(selected.getLatitude()) : "");
        longitudeField.setText(selected.getLongitude() != null ? String.valueOf(selected.getLongitude()) : "");
        photoLabel.setText(selected.getPhotoPath() != null ? I18n.get("report.photo_existing") : I18n.get("report.photo_none"));
        formTitleLabel.setText(I18n.get("report.form_edit", editingReportId));
        formTitleLabel.setForeground(UITheme.ACCENT);
        submitButton.setText(I18n.get("report.save"));
        cancelEditButton.setVisible(true);
    }

    private void handleImport() {
        JFileChooser chooser = new JFileChooser(Path.of("exports").toFile());
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                "CSV atau Excel (*.csv, *.xlsx)", "csv", "xlsx"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path file = chooser.getSelectedFile().toPath();
        try {
            ImportService importSvc = new ImportService();
            ImportService.ImportResult result;
            if (file.toString().toLowerCase().endsWith(".xlsx")) {
                result = importSvc.importExcel(file, currentUser.getId());
            } else {
                result = importSvc.importCsv(file, currentUser.getId());
            }
            auditService.log(currentUser, "IMPORT_DATA", "FIRE_REPORT", null, result.summary());
            JOptionPane.showMessageDialog(this, result.summary(), "Import Selesai", JOptionPane.INFORMATION_MESSAGE);
            if (!result.errors().isEmpty()) {
                StringBuilder sb = new StringBuilder("Error:\n");
                result.errors().stream().limit(10).forEach(e -> sb.append("• ").append(e).append("\n"));
                JOptionPane.showMessageDialog(this, sb.toString(), "Detail Error", JOptionPane.WARNING_MESSAGE);
            }
            loadReports();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Import gagal:\n" + ex.getMessage(), "Kesalahan", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cancelEdit() {
        editingReportId = null;
        clearForm();
        formTitleLabel.setText(I18n.get("report.form_title"));
        formTitleLabel.setForeground(UITheme.TEXT_PRIMARY);
        submitButton.setText(I18n.get("report.submit"));
        cancelEditButton.setVisible(false);
    }

    private void clearForm() {
        locationField.setText(""); causeField.setText(""); lossField.setText("");
        descriptionArea.setText(""); latitudeField.setText(""); longitudeField.setText("");
        severityCombo.setSelectedIndex(0); selectedPhotoPath = null;
        photoLabel.setText(I18n.get("report.photo_none"));
    }

    private Double parseCoord(String text) {
        if (text == null || text.isBlank()) return null;
        try { return Double.parseDouble(text.trim()); } catch (NumberFormatException ex) { return null; }
    }

    private JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 12));
        label.setForeground(UITheme.TEXT_SECONDARY);
        return label;
    }

    private void openNewReportDialog() {
        clearForm();
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), "Buat Laporan Baru", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        JScrollPane formScroll = buildScrollableFormPanel();
        formScroll.setBorder(null);
        dialog.add(formScroll);
        dialog.pack();
        dialog.setSize(400, 600);
        dialog.setLocationRelativeTo(SwingUtilities.getWindowAncestor(this));
        dialog.setVisible(true);
    }

    private List<FireReport> getAllFilteredReports() throws SQLException {
        ReportFilter filter = new ReportFilter();
        filter.setKeyword(searchField.getText());
        filter.setRiskLevel((String) riskFilterCombo.getSelectedItem());
        filter.setStatus((String) statusFilterCombo.getSelectedItem());
        java.time.LocalDate dateFrom = parseDate(dateFromField.getText());
        java.time.LocalDate dateTo = parseDate(dateToField.getText());
        if (dateFrom != null) filter.setDateFrom(dateFrom);
        if (dateTo != null) filter.setDateTo(dateTo);
        if (!currentUser.can(Permission.VIEW_ALL_REPORTS))
            filter.setReporterId(currentUser.getId());
        return reportDAO.searchReports(filter);
    }
}
