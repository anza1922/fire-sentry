package com.firesentry.model;

/**
 * Daftar izin (hak akses) yang berlaku dalam sistem Fire Sentry.
 *
 * Mapping role ke izin:
 *
 * ADMIN    : memiliki semua izin (User.can() selalu true untuk ADMIN)
 * PETUGAS  : hanya izin yang eksplisit diizinkan di User.can()
 */
public enum Permission {

    // ── Umum ──────────────────────────────────────────────────────────────────
    /** Dapat login ke sistem */
    LOGIN,

    /** Dapat mengakses halaman dashboard */
    VIEW_DASHBOARD,

    // ── Laporan Kebakaran ─────────────────────────────────────────────────────
    /** Dapat menambah laporan kebakaran baru */
    ADD_REPORT,

    /** Dapat mengedit laporan yang dibuat oleh dirinya sendiri */
    EDIT_OWN_REPORT,

    /** Dapat melihat laporan milik dirinya sendiri */
    VIEW_OWN_REPORTS,

    /** Dapat melihat SEMUA laporan (semua pelapor) */
    VIEW_ALL_REPORTS,

    /** Dapat mengubah status laporan (BARU → DIPROSES → SELESAI) */
    UPDATE_REPORT_STATUS,

    /** Dapat menghapus laporan */
    DELETE_REPORT,

    // ── Analisis & Statistik ──────────────────────────────────────────────────
    /** Dapat melihat hasil analisis risiko dan grafik statistik */
    VIEW_RISK_ANALYSIS,

    /** Dapat melihat status laporan yang sedang berjalan */
    VIEW_REPORT_STATUS,

    // ── Export ────────────────────────────────────────────────────────────────
    /** Dapat mengekspor data ke PDF / Excel */
    EXPORT_DATA,

    // ── Manajemen Pengguna ────────────────────────────────────────────────────
    /** Dapat mengelola akun pengguna (lihat, tambah, ubah) */
    MANAGE_USERS,

    /** Dapat menghapus akun pengguna */
    DELETE_USER,

    /** Dapat mengubah role / hak akses pengguna lain */
    CHANGE_USER_ROLE,

    // ── Sistem ────────────────────────────────────────────────────────────────
    /** Dapat melihat audit log aktivitas sistem */
    VIEW_AUDIT_LOG,

    /** Dapat menjalankan backup database */
    BACKUP_DATABASE,

    /** Dapat mengubah pengaturan sistem */
    MANAGE_SETTINGS
}
