package com.firesentry.view.panel;

import com.firesentry.dao.AuditLogDAO;
import com.firesentry.model.AuditLog;
import com.firesentry.view.theme.UITheme;
import com.firesentry.util.I18n;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class AuditLogPanel extends JPanel {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private final AuditLogDAO auditLogDAO = new AuditLogDAO();
    private final DefaultTableModel tableModel;
    private final JLabel emptyLabel;

    public AuditLogPanel() {
        setLayout(new BorderLayout(0, 16));
        setBackground(UITheme.BACKGROUND);
        setBorder(new EmptyBorder(24, 28, 24, 28));

        add(UITheme.createPageHeader(I18n.get("audit.title"), I18n.get("audit.subtitle")), BorderLayout.NORTH);

        tableModel = new DefaultTableModel(
                new Object[]{"Waktu", "User", "Aksi", "Entitas", "ID", "Detail"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable table = new JTable(tableModel);
        UITheme.styleTable(table);
        table.getColumnModel().getColumn(0).setPreferredWidth(140);
        table.getColumnModel().getColumn(1).setPreferredWidth(100);
        table.getColumnModel().getColumn(2).setPreferredWidth(120);
        table.getColumnModel().getColumn(3).setPreferredWidth(80);
        table.getColumnModel().getColumn(4).setPreferredWidth(40);
        table.getColumnModel().getColumn(4).setMaxWidth(60);
        table.getColumnModel().getColumn(5).setPreferredWidth(300);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
        table.getTableHeader().setToolTipText("Klik header kolom untuk mengurutkan");

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(UITheme.cardBorder());
        scroll.getViewport().setBackground(UITheme.SURFACE);

        emptyLabel = new JLabel(I18n.get("audit.empty"), SwingConstants.CENTER);
        emptyLabel.setFont(UITheme.FONT_SUBHEADING);
        emptyLabel.setForeground(UITheme.TEXT_SECONDARY);
        emptyLabel.setVisible(false);

        JLayeredPane layered = new JLayeredPane();
        layered.setLayout(new OverlayLayout(layered));
        layered.add(scroll, JLayeredPane.DEFAULT_LAYER);
        layered.add(emptyLabel, JLayeredPane.PALETTE_LAYER);

        add(layered, BorderLayout.CENTER);

        JLabel countLabel = new JLabel(I18n.get("audit.count"));
        countLabel.setFont(UITheme.FONT_SMALL);
        countLabel.setForeground(UITheme.TEXT_SECONDARY);

        JButton refresh = UITheme.createSecondaryButton(I18n.get("audit.refresh"));
        refresh.addActionListener(e -> loadLogs());

        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        south.add(countLabel, BorderLayout.WEST);
        south.add(refresh, BorderLayout.EAST);
        add(south, BorderLayout.SOUTH);

        new javax.swing.SwingWorker<Void,Void>(){@Override protected Void doInBackground(){try{loadLogs();}catch(Exception e){} return null;}}.execute();
    }

    public void loadLogs() {
        try {
            List<AuditLog> logs = auditLogDAO.getRecentLogs(200);
            tableModel.setRowCount(0);
            for (AuditLog log : logs) {
                tableModel.addRow(new Object[]{
                        log.getCreatedAt() != null ? log.getCreatedAt().format(FORMAT) : "-",
                        log.getUsername(),
                        log.getAction(),
                        log.getEntityType(),
                        log.getEntityId(),
                        log.getDetails()
                });
            }
            emptyLabel.setVisible(logs.isEmpty());
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Gagal memuat audit log:\n" + ex.getMessage(),
                    "Kesalahan Database", JOptionPane.ERROR_MESSAGE);
        }
    }
}
