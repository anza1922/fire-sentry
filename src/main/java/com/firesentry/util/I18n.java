package com.firesentry.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

/**
 * Internasionalisasi Fire Sentry.
 * Membaca dari messages.properties (id) atau messages_en.properties.
 * Jika file tidak ditemukan, fallback ke teks hardcoded agar aplikasi
 * tetap bisa berjalan.
 */
public class I18n {

    private static final Logger log = LoggerFactory.getLogger(I18n.class);
    private static String currentLang = "id";
    private static ResourceBundle bundle = tryLoad("id");

    private I18n() {}

    public static void setLanguage(String lang) {
        if (lang == null || lang.isBlank()) return;
        String normalized = lang.trim().toLowerCase().equals("en") ? "en" : "id";
        if (!normalized.equals(currentLang)) {
            currentLang = normalized;
            bundle = tryLoad(normalized);
        }
    }

    public static String getCurrentLang() { return currentLang; }

    public static String get(String key, Object... args) {
        String text = null;

        // 1. Coba dari ResourceBundle
        if (bundle != null) {
            try {
                text = bundle.getString(key);
            } catch (MissingResourceException ignored) {}
        }

        // 2. Fallback ke hardcoded jika tidak ada di bundle
        if (text == null) {
            text = hardcoded(key);
        }

        if (args.length > 0) {
            try { return MessageFormat.format(text, args); }
            catch (Exception e) { return text; }
        }
        return text;
    }

    private static ResourceBundle tryLoad(String lang) {
        // Coba beberapa strategi load
        String[] basenames = {"messages_" + lang, "messages"};
        for (String base : basenames) {
            try {
                ResourceBundle rb = ResourceBundle.getBundle(base, Locale.ROOT,
                        I18n.class.getClassLoader());
                log.debug("I18n bundle loaded: {}", base);
                return rb;
            } catch (MissingResourceException ignored) {}
        }
        log.warn("I18n: tidak dapat load bundle, menggunakan hardcoded fallback");
        return null;
    }

    /** Hardcoded fallback — tetap fungsional walau properties file tidak ada. */
    private static String hardcoded(String key) {
        return switch (key) {
            case "app.title"           -> "Fire Sentry";
            case "app.subtitle"        -> "Sistem Pelaporan & Analisis Risiko Kebakaran";
            case "login.title"         -> "Selamat Datang";
            case "login.subtitle"      -> "Masuk ke akun Anda untuk melanjutkan";
            case "login.username"      -> "Username";
            case "login.password"      -> "Password";
            case "login.button"        -> "Masuk";
            case "login.forgot"        -> "Hubungi Administrator jika lupa password";
            case "login.failed"        -> "Username atau password salah, atau akun nonaktif";
            case "login.blocked"       -> "Akun diblokir. Coba lagi dalam {0} detik.";
            case "login.empty"         -> "Username dan password wajib diisi";
            case "dashboard.title"     -> "Dashboard";
            case "dashboard.subtitle"  -> "Selamat datang, {0}.";
            case "dashboard.total"     -> "Total Laporan";
            case "dashboard.today"     -> "Laporan Hari Ini";
            case "dashboard.pending"   -> "Menunggu Tindak";
            case "dashboard.critical"  -> "Risiko Kritis";
            case "dashboard.recent"    -> "10 Laporan Terbaru";
            case "dashboard.critical_title" -> "Laporan Kritis Belum Ditangani";
            case "dashboard.refresh"   -> "Refresh";
            case "report.title"        -> "Pelaporan Kejadian Kebakaran";
            case "report.subtitle_admin"   -> "Kelola semua laporan kebakaran";
            case "report.subtitle_petugas" -> "Buat laporan kejadian kebakaran baru";
            case "report.location"     -> "Lokasi";
            case "report.cause"        -> "Penyebab Kebakaran";
            case "report.severity"     -> "Tingkat Keparahan";
            case "report.loss"         -> "Estimasi Kerugian (Rp)";
            case "report.description"  -> "Deskripsi Kejadian";
            case "report.latitude"     -> "Latitude (GPS)";
            case "report.longitude"    -> "Longitude (GPS)";
            case "report.photo"        -> "Foto Bukti";
            case "report.form_title"   -> "Form Laporan Baru";
            case "report.form_edit"    -> "Edit Laporan #{0}";
            case "report.submit"       -> "Hitung Risiko & Simpan";
            case "report.save"         -> "Simpan Perubahan";
            case "report.cancel"       -> "Batal Edit";
            case "report.delete"       -> "Hapus Laporan";
            case "report.export_csv"   -> "Export CSV";
            case "report.export_pdf"   -> "Export PDF";
            case "report.export_html"  -> "Export HTML";
            case "report.filter"       -> "Filter";
            case "report.reset"        -> "Reset";
            case "report.photo_pick"   -> "Pilih Foto...";
            case "report.photo_none"   -> "Belum ada foto dipilih";
            case "report.photo_existing" -> "Foto ada (upload baru untuk ganti)";
            case "report.cari_gps"     -> "Cari GPS";
            case "report.gps_found"    -> "Koordinat ditemukan:\nLat: {0}\nLng: {1}\n\n{2}";
            case "report.gps_notfound" -> "Tidak dapat menemukan koordinat untuk lokasi tersebut.";
            case "report.status_label" -> "Ubah status:";
            case "report.status_update" -> "Update Status";
            case "report.view_photo"   -> "Lihat Foto";
            case "report.open_maps"    -> "Buka Maps";
            case "report.edit"         -> "Edit Laporan";
            case "risk.title"          -> "Analisis Risiko Kebakaran";
            case "risk.subtitle"       -> "Statistik, trend bulanan, peta lokasi, dan area paling rawan";
            case "risk.refresh"        -> "Refresh Analisis";
            case "settings.title"      -> "Pengaturan & Sistem";
            case "settings.subtitle"   -> "Backup database, REST API, dan konfigurasi aplikasi";
            case "settings.backup"     -> "Backup Database";
            case "settings.backup_desc" -> "Cadangkan seluruh data ke file SQL di folder backups/.";
            case "settings.backup_btn"  -> "Backup Sekarang";
            case "settings.backup_last" -> "Belum ada backup pada sesi ini.";
            case "settings.backup_success" -> "Backup berhasil: {0}";
            case "settings.password"    -> "Ganti Password";
            case "settings.password_desc" -> "Ubah password akun Anda.";
            case "settings.password_old"  -> "Password Lama:";
            case "settings.password_new"  -> "Password Baru:";
            case "settings.password_confirm" -> "Konfirmasi:";
            case "settings.password_btn"  -> "Ganti Password";
            case "settings.scheduler"   -> "Laporan Berkala Otomatis";
            case "settings.scheduler_desc" -> "Export laporan secara otomatis.";
            case "settings.scheduler_daily"  -> "Aktifkan Harian";
            case "settings.scheduler_weekly" -> "Aktifkan Mingguan";
            case "settings.scheduler_stop"   -> "Hentikan";
            case "settings.scheduler_status" -> "Status: {0}";
            case "settings.api"         -> "REST API (Mobile)";
            case "settings.api_desc"    -> "API berjalan otomatis saat aplikasi dibuka.";
            case "settings.api_status"  -> "Status: {0} di port {1}";
            case "settings.folders"     -> "Folder Aplikasi";
            case "settings.folders_desc" -> "Lokasi penyimpanan file pendukung.";
            case "user.title"           -> "Manajemen User";
            case "user.subtitle"        -> "Kelola akun admin dan petugas lapangan";
            case "user.detail"          -> "Detail User";
            case "user.username"        -> "Username";
            case "user.full_name"       -> "Nama Lengkap";
            case "user.password_hint"   -> "Password (kosongkan jika tidak diubah)";
            case "user.role"            -> "Role";
            case "user.status"          -> "Status";
            case "user.add"             -> "Tambah";
            case "user.update"          -> "Update";
            case "user.delete"          -> "Hapus";
            case "user.clear"           -> "Form Baru";
            case "audit.title"          -> "Audit Log";
            case "audit.subtitle"       -> "Riwayat aktivitas pengguna dan sistem";
            case "audit.count"          -> "Menampilkan 200 entri terakhir";
            case "audit.refresh"        -> "Refresh Log";
            case "audit.empty"          -> "Belum ada aktivitas tercatat.";
            case "logout.confirm"       -> "Yakin ingin logout?";
            case "session.expired"      -> "Sesi Anda telah berakhir. Silakan login kembali.";
            case "dark_mode"            -> "Mode Gelap";
            case "language"             -> "Bahasa";
            case "menu.dashboard"       -> "Dashboard";
            case "menu.users"           -> "Manajemen User";
            case "menu.reports"         -> "Data Laporan";
            case "menu.risk"            -> "Analisis Risiko";
            case "menu.audit"           -> "Audit Log";
            case "menu.settings"        -> "Pengaturan";
            case "menu.report_new"      -> "Lapor Kebakaran";
            case "sidebar.menu"         -> "MENU";
            case "sidebar.footer"       -> "v2.0.0 | API :{0}";
            case "filter_search"        -> "Cari:";
            case "filter_risk"          -> "Risiko:";
            case "filter_status"        -> "Status:";
            case "filter_date_from"     -> "Dari:";
            case "filter_date_to"       -> "s/d:";
            default -> key; // Return key jika tidak ada mapping
        };
    }
}
