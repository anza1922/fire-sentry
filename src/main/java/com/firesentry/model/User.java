package com.firesentry.model;

/**
 * Representasi data pengguna sistem (admin atau petugas).
 * Gunakan {@link #can(Permission)} untuk memeriksa hak akses
 * secara terpusat daripada membandingkan string role secara langsung.
 */
public class User {

    private int id;
    private String username;
    private String password; // hash, jangan pernah simpan plain text
    private String fullName;
    private String role;     // "ADMIN" atau "PETUGAS"
    private String status;   // "AKTIF" atau "NONAKTIF"

    public User() {
    }

    public User(int id, String username, String fullName, String role, String status) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.role = role;
        this.status = status;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(role);
    }

    public boolean isPetugas() {
        return "PETUGAS".equalsIgnoreCase(role);
    }

    /**
     * Memeriksa apakah user memiliki izin tertentu berdasarkan role-nya.
     * Digunakan untuk pengecekan hak akses terpusat.
     */
    public boolean can(Permission permission) {
        if (isAdmin()) {
            // Admin memiliki semua izin
            return true;
        }
        // Izin yang diperbolehkan untuk Petugas
        return switch (permission) {
            case LOGIN,
                 VIEW_DASHBOARD,
                 ADD_REPORT,
                 EDIT_OWN_REPORT,
                 VIEW_OWN_REPORTS,
                 VIEW_RISK_ANALYSIS,
                 VIEW_REPORT_STATUS -> true;
            // Izin eksklusif Admin
            case MANAGE_USERS,
                 DELETE_USER,
                 CHANGE_USER_ROLE,
                 VIEW_ALL_REPORTS,
                 UPDATE_REPORT_STATUS,
                 DELETE_REPORT,
                 EXPORT_DATA,
                 VIEW_AUDIT_LOG,
                 BACKUP_DATABASE,
                 MANAGE_SETTINGS -> false;
        };
    }

    @Override
    public String toString() {
        return fullName + " (" + role + ")";
    }
}
