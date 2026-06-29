package com.firesentry.view.panel;

import com.firesentry.config.AppContext;
import com.firesentry.dao.UserDAO;
import com.firesentry.model.User;
import com.firesentry.view.theme.UITheme;
import com.firesentry.util.I18n;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;

public class UserManagementPanel extends JPanel {

    private final UserDAO userDAO = new UserDAO();
    private final User adminUser;

    private final DefaultTableModel tableModel;
    private final JTable table;

    private final JTextField usernameField = new JTextField(15);
    private final JTextField fullNameField = new JTextField(15);
    private final JPasswordField passwordField = new JPasswordField(15);
    private final JComboBox<String> roleCombo = new JComboBox<>(new String[]{"ADMIN", "PETUGAS"});
    private final JComboBox<String> statusCombo = new JComboBox<>(new String[]{"AKTIF", "NONAKTIF"});

    private Integer selectedUserId = null;

    public UserManagementPanel(User adminUser) {
        this.adminUser = adminUser;
        setLayout(new BorderLayout(0, 16));
        setBackground(UITheme.BACKGROUND);
        setBorder(new EmptyBorder(24, 28, 24, 28));

        add(UITheme.createPageHeader(
                I18n.get("user.title"),
                I18n.get("user.subtitle")
        ), BorderLayout.NORTH);

        tableModel = new DefaultTableModel(new Object[]{"ID", "Username", I18n.get("user.full_name"), I18n.get("user.role"), I18n.get("user.status")}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        UITheme.styleTable(table);
        table.getColumnModel().getColumn(0).setPreferredWidth(50);
        table.getColumnModel().getColumn(0).setMaxWidth(60);
        table.getColumnModel().getColumn(1).setPreferredWidth(150);
        table.getColumnModel().getColumn(2).setPreferredWidth(250);
        table.getColumnModel().getColumn(3).setPreferredWidth(100);
        table.getColumnModel().getColumn(4).setPreferredWidth(100);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.getColumnModel().getColumn(3).setCellRenderer(createRoleRenderer());
        table.getColumnModel().getColumn(4).setCellRenderer(createStatusRenderer());
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) onTableRowSelected();
        });

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(UITheme.cardBorder());
        tableScroll.getViewport().setBackground(UITheme.SURFACE);
        tableScroll.setPreferredSize(new Dimension(640, 0));

        JScrollPane formScroll = new JScrollPane(buildFormPanel(),
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        formScroll.setBorder(null);
        formScroll.getViewport().setBackground(UITheme.SURFACE);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tableScroll, formScroll);
        splitPane.setResizeWeight(0.62);
        splitPane.setBorder(null);
        splitPane.setDividerSize(8);
        splitPane.setBackground(UITheme.BACKGROUND);
        splitPane.setMinimumSize(new Dimension(0, 0));
        tableScroll.setMinimumSize(new Dimension(220, 0));
        formScroll.setMinimumSize(new Dimension(260, 0));

        add(splitPane, BorderLayout.CENTER);
        new javax.swing.SwingWorker<Void,Void>(){@Override protected Void doInBackground(){try{loadUsers();}catch(Exception e){} return null;}}.execute();
    }

    private JPanel buildFormPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(UITheme.SURFACE);
        panel.setBorder(UITheme.cardBorder());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 0, 12, 0);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;
        gbc.weightx = 1;

        int row = 0;

        JLabel formTitle = new JLabel(I18n.get("user.detail"));
        formTitle.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 15));
        formTitle.setForeground(UITheme.TEXT_PRIMARY);
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 16, 0);
        panel.add(formTitle, gbc);
        gbc.insets = new Insets(4, 0, 12, 0);

        gbc.gridy = row++;
        panel.add(createFieldLabel(I18n.get("user.username")), gbc);
        UITheme.styleTextField(usernameField);
        gbc.gridy = row++;
        panel.add(usernameField, gbc);

        gbc.gridy = row++;
        panel.add(createFieldLabel(I18n.get("user.full_name")), gbc);
        UITheme.styleTextField(fullNameField);
        gbc.gridy = row++;
        panel.add(fullNameField, gbc);

        gbc.gridy = row++;
        panel.add(createFieldLabel(I18n.get("user.password_hint")), gbc);
        UITheme.stylePasswordField(passwordField);
        gbc.gridy = row++;
        panel.add(passwordField, gbc);

        gbc.gridy = row++;
        panel.add(createFieldLabel(I18n.get("user.role")), gbc);
        UITheme.styleComboBox(roleCombo);
        gbc.gridy = row++;
        panel.add(roleCombo, gbc);

        gbc.gridy = row++;
        panel.add(createFieldLabel(I18n.get("user.status")), gbc);
        UITheme.styleComboBox(statusCombo);
        gbc.gridy = row++;
        panel.add(statusCombo, gbc);

        JPanel buttonPanel = new JPanel(new GridLayout(2, 2, 10, 10));
        buttonPanel.setOpaque(false);

        JButton addButton = UITheme.createPrimaryButton(I18n.get("user.add"));
        JButton updateButton = UITheme.createSecondaryButton(I18n.get("user.update"));
        JButton deleteButton = UITheme.createSecondaryButton(I18n.get("user.delete"));
        deleteButton.setForeground(UITheme.DANGER);
        JButton clearButton = UITheme.createSecondaryButton(I18n.get("user.clear"));

        addButton.addActionListener(e -> handleAdd());
        updateButton.addActionListener(e -> handleUpdate());
        deleteButton.addActionListener(e -> handleDelete());
        clearButton.addActionListener(e -> clearForm());

        buttonPanel.add(addButton);
        buttonPanel.add(updateButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(clearButton);

        gbc.gridy = row;
        gbc.insets = new Insets(8, 0, 0, 0);
        panel.add(buttonPanel, gbc);

        usernameField.addActionListener(e -> fullNameField.requestFocus());
        fullNameField.addActionListener(e -> passwordField.requestFocus());
        passwordField.addActionListener(e -> handleAdd());

        return panel;
    }

    private JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 12));
        label.setForeground(UITheme.TEXT_SECONDARY);
        return label;
    }

    private DefaultTableCellRenderer createRoleRenderer() {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(SwingConstants.CENTER);
                if (value != null && "ADMIN".equalsIgnoreCase(value.toString())) {
                    setForeground(isSelected ? UITheme.TEXT_PRIMARY : UITheme.PRIMARY);
                    setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 12));
                }
                return this;
            }
        };
    }

    private DefaultTableCellRenderer createStatusRenderer() {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(SwingConstants.CENTER);
                if (value != null) {
                    boolean active = "AKTIF".equalsIgnoreCase(value.toString());
                    setForeground(isSelected ? UITheme.TEXT_PRIMARY : (active ? UITheme.SUCCESS : UITheme.DANGER));
                    setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 12));
                }
                return this;
            }
        };
    }

    private void onTableRowSelected() {
        int selectedRow = table.getSelectedRow();
        if (selectedRow < 0) return;

        selectedUserId = (Integer) tableModel.getValueAt(selectedRow, 0);
        usernameField.setText((String) tableModel.getValueAt(selectedRow, 1));
        usernameField.setEditable(false);
        fullNameField.setText((String) tableModel.getValueAt(selectedRow, 2));
        roleCombo.setSelectedItem(tableModel.getValueAt(selectedRow, 3));
        statusCombo.setSelectedItem(tableModel.getValueAt(selectedRow, 4));
        passwordField.setText("");
    }

    private void loadUsers() {
        try {
            List<User> users = userDAO.getAllUsers();
            tableModel.setRowCount(0);
            for (User u : users) {
                tableModel.addRow(new Object[]{u.getId(), u.getUsername(), u.getFullName(), u.getRole(), u.getStatus()});
            }
        } catch (SQLException ex) {
            showError("Gagal memuat data user", ex);
        }
    }

    private void handleAdd() {
        String username = usernameField.getText().trim();
        String fullName = fullNameField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (username.isEmpty() || fullName.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Username, nama lengkap, dan password wajib diisi.",
                    "Input tidak lengkap", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            if (userDAO.usernameExists(username)) {
                JOptionPane.showMessageDialog(this, "Username sudah digunakan.",
                        "Username sudah ada", JOptionPane.WARNING_MESSAGE);
                return;
            }

            User user = new User();
            user.setUsername(username);
            user.setFullName(fullName);
            user.setRole((String) roleCombo.getSelectedItem());
            user.setStatus((String) statusCombo.getSelectedItem());

            userDAO.addUser(user, password);
            AppContext.AUDIT.log(adminUser, "TAMBAH_USER", "USER", null, "Username: " + username);
            JOptionPane.showMessageDialog(this, "User berhasil ditambahkan.",
                    "Berhasil", JOptionPane.INFORMATION_MESSAGE);
            clearForm();
            loadUsers();
        } catch (SQLException ex) {
            showError("Gagal menambahkan user", ex);
        }
    }

    private void handleUpdate() {
        if (selectedUserId == null) {
            JOptionPane.showMessageDialog(this, "Pilih user dari tabel terlebih dahulu.",
                    "Belum ada yang dipilih", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String fullName = fullNameField.getText().trim();
        if (fullName.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nama lengkap wajib diisi.",
                    "Input tidak lengkap", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            User user = new User();
            user.setId(selectedUserId);
            user.setFullName(fullName);
            user.setRole((String) roleCombo.getSelectedItem());
            user.setStatus((String) statusCombo.getSelectedItem());

            String newPassword = new String(passwordField.getPassword());
            userDAO.updateUser(user, newPassword);

            AppContext.AUDIT.log(adminUser, "UPDATE_USER", "USER", selectedUserId, fullName);
            JOptionPane.showMessageDialog(this, "Data user berhasil diperbarui.",
                    "Berhasil", JOptionPane.INFORMATION_MESSAGE);
            clearForm();
            loadUsers();
        } catch (SQLException ex) {
            showError("Gagal memperbarui user", ex);
        }
    }

    private void handleDelete() {
        if (selectedUserId == null) {
            JOptionPane.showMessageDialog(this, "Pilih user dari tabel terlebih dahulu.",
                    "Belum ada yang dipilih", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (selectedUserId.equals(adminUser.getId())) {
            JOptionPane.showMessageDialog(this,
                    "Anda tidak dapat menghapus akun Anda sendiri.",
                    "Operasi Tidak Diizinkan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            int selectedRow = table.getSelectedRow();
            String selectedRole = selectedRow >= 0
                    ? (String) tableModel.getValueAt(selectedRow, 3)
                    : "";
            if ("ADMIN".equalsIgnoreCase(selectedRole) && userDAO.countAdmins() <= 1) {
                JOptionPane.showMessageDialog(this,
                        "Tidak dapat menghapus Admin terakhir.",
                        "Operasi Tidak Diizinkan", JOptionPane.ERROR_MESSAGE);
                return;
            }
        } catch (SQLException ex) {
            showError("Gagal memverifikasi jumlah admin", ex);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Yakin ingin menghapus user ini?", "Konfirmasi Hapus",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        try {
            userDAO.deleteUser(selectedUserId);
            AppContext.AUDIT.log(adminUser, "HAPUS_USER", "USER", selectedUserId, "User dihapus");
            JOptionPane.showMessageDialog(this, "User berhasil dihapus.",
                    "Berhasil", JOptionPane.INFORMATION_MESSAGE);
            clearForm();
            loadUsers();
        } catch (SQLException ex) {
            showError("Gagal menghapus user", ex);
        }
    }

    private void clearForm() {
        selectedUserId = null;
        usernameField.setText("");
        usernameField.setEditable(true);
        fullNameField.setText("");
        passwordField.setText("");
        roleCombo.setSelectedIndex(0);
        statusCombo.setSelectedIndex(0);
        table.clearSelection();
    }

    private void showError(String message, SQLException ex) {
        JOptionPane.showMessageDialog(this, message + ":\n" + ex.getMessage(),
                "Kesalahan Database", JOptionPane.ERROR_MESSAGE);
    }
}
