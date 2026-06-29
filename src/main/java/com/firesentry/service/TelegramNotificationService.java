package com.firesentry.service;

import com.firesentry.model.FireReport;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Service notifikasi Telegram — realtime, non-blocking.
 *
 * Token dan Chat ID dibaca setiap kali kirim (tidak di-cache di konstruktor)
 * sehingga perubahan konfigurasi dari SettingsPanel langsung berlaku
 * tanpa restart aplikasi.
 *
 * Pengiriman dilakukan di thread pool terpisah agar tidak memblokir EDT.
 */
public class TelegramNotificationService {

    private static final Logger log = LoggerFactory.getLogger(TelegramNotificationService.class);
    private static final String API_BASE = "https://api.telegram.org/bot";
    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    // Thread pool kecil untuk pengiriman async
    private final ExecutorService executor = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "telegram-notify");
        t.setDaemon(true);
        return t;
    });

    public TelegramNotificationService() {
        // Tidak ada inisialisasi — token dibaca dinamis setiap send()
    }

    /**
     * Kirim notifikasi laporan kritis. Non-blocking — dikirim di background thread.
     */
    public void notifyCriticalReport(FireReport report) {
        String token  = getConfig("TELEGRAM_BOT_TOKEN");
        String chatId = getConfig("TELEGRAM_CHAT_ID");

        if (token.isEmpty() || chatId.isEmpty()) {
            log.debug("Telegram tidak dikonfigurasi, notifikasi dilewati.");
            return;
        }

        String tanggal = report.getReportDate() != null
                ? report.getReportDate().format(DATE_FMT) : "-";
        String penyebab = report.getFireCause() != null && !report.getFireCause().isBlank()
                ? report.getFireCause() : "Tidak diketahui";
        String kerugian = report.getEstimatedLoss() != null
                ? String.format("Rp %,.0f", report.getEstimatedLoss().doubleValue()) : "-";
        String koordinat = (report.getLatitude() != null && report.getLongitude() != null)
                ? String.format("https://maps.google.com/?q=%.6f,%.6f",
                  report.getLatitude(), report.getLongitude())
                : "Tidak tersedia";

        String message = String.format(
                "🔥 *LAPORAN KEBAKARAN KRITIS*\n" +
                "━━━━━━━━━━━━━━━━━━━━━\n" +
                "🆔 *ID:* #%d\n" +
                "📍 *Lokasi:* %s\n" +
                "🕐 *Waktu:* %s\n" +
                "⚡ *Penyebab:* %s\n" +
                "📊 *Keparahan:* %s\n" +
                "💰 *Kerugian:* %s\n" +
                "⚠️ *Skor Risiko:* %d — *%s*\n" +
                "🗺 *GPS:* %s\n" +
                "━━━━━━━━━━━━━━━━━━━━━",
                report.getId(),
                escapeMd(report.getLocation()),
                tanggal,
                escapeMd(penyebab),
                escapeMd(report.getSeverityLevel()),
                kerugian,
                report.getRiskScore(),
                escapeMd(report.getRiskLevel()),
                koordinat
        );

        // Inline keyboard dengan tombol interaktif
        String keyboard = String.format(
                "{\"inline_keyboard\":[[" +
                "{\"text\":\"✅ Verifikasi\",\"callback_data\":\"verify_%d\"}," +
                "{\"text\":\"🔄 Proses\",\"callback_data\":\"process_%d\"}" +
                "],[" +
                "{\"text\":\"✅ Selesai\",\"callback_data\":\"resolve_%d\"}," +
                "{\"text\":\"📍 Lokasi\",\"callback_data\":\"location_%d\"}" +
                "]]}",
                report.getId(), report.getId(), report.getId(), report.getId()
        );

        sendAsync(token, chatId, message, keyboard);
    }

    /**
     * Kirim pesan teks bebas ke Telegram. Non-blocking.
     */
    public void sendAsync(String token, String chatId, String message) {
        sendAsync(token, chatId, message, null);
    }

    /**
     * Kirim pesan dengan inline keyboard. Non-blocking.
     */
    public void sendAsync(String token, String chatId, String message, String keyboard) {
        executor.submit(() -> {
            try {
                doSend(token, chatId, message, keyboard);
            } catch (Exception e) {
                log.error("Gagal kirim Telegram: {}", e.getMessage());
            }
        });
    }

    /**
     * Kirim pesan sinkron (untuk test koneksi dari SettingsPanel).
     * @return true jika berhasil
     */
    public boolean sendSync(String token, String chatId, String message) {
        try {
            doSend(token, chatId, message, null);
            return true;
        } catch (Exception e) {
            log.error("Test Telegram gagal: {}", e.getMessage());
            return false;
        }
    }

    /** Cek apakah Telegram sudah dikonfigurasi. */
    public boolean isConfigured() {
        return !getConfig("TELEGRAM_BOT_TOKEN").isEmpty()
                && !getConfig("TELEGRAM_CHAT_ID").isEmpty();
    }

    // ── Internal ──────────────────────────────────────────────────────────

    private void doSend(String token, String chatId, String text, String keyboard) throws IOException {
        String url = API_BASE + token + "/sendMessage";

        // Bangun JSON body — pakai Markdown
        StringBuilder json = new StringBuilder();
        json.append("{\"chat_id\":\"").append(chatId).append("\",");
        json.append("\"text\":\"").append(text.replace("\"", "\\\"").replace("\n", "\\n")).append("\",");
        json.append("\"parse_mode\":\"Markdown\"");

        if (keyboard != null && !keyboard.isEmpty()) {
            json.append(",\"reply_markup\":").append(keyboard);
        }

        json.append("}");

        try (CloseableHttpClient client = HttpClients.createDefault()) {
            HttpPost post = new HttpPost(url);
            post.setHeader("Content-Type", "application/json; charset=UTF-8");
            post.setEntity(new StringEntity(json.toString(), StandardCharsets.UTF_8));

            client.execute(post, response -> {
                int status = response.getStatusLine().getStatusCode();
                if (status == 200) {
                    log.info("Telegram notifikasi terkirim ke chat_id={}", chatId);
                } else {
                    // Baca body untuk debug
                    String body = new String(
                            response.getEntity().getContent().readAllBytes(),
                            StandardCharsets.UTF_8);
                    log.warn("Telegram API error {}: {}", status, body);
                    throw new IOException("Telegram API error " + status + ": " + body);
                }
                return null;
            });
        }
    }

    /**
     * Baca konfigurasi dari: System env → System property (diset SettingsPanel)
     * → file ~/.fire-sentry/notifications.properties.
     * Dibaca fresh setiap panggilan — perubahan UI langsung berlaku.
     */
    String getConfig(String key) {
        // 1. Env var (set sebelum launch)
        String val = System.getenv(key);
        if (val != null && !val.isEmpty()) return val;

        // 2. System property (diset oleh SettingsPanel.saveNotificationConfig)
        val = System.getProperty(key);
        if (val != null && !val.isEmpty()) return val;

        // 3. File preferences (untuk sesi baru setelah restart)
        try {
            java.io.File f = new java.io.File(
                    System.getProperty("user.home") + java.io.File.separator
                    + ".fire-sentry" + java.io.File.separator + "notifications.properties");
            if (f.exists()) {
                java.util.Properties p = new java.util.Properties();
                try (java.io.InputStream in = new java.io.FileInputStream(f)) {
                    p.load(in);
                }
                val = p.getProperty(key, "");
                if (!val.isEmpty()) {
                    // Cache ke System property supaya tidak baca file terus
                    System.setProperty(key, val);
                    return val;
                }
            }
        } catch (Exception e) {
            log.debug("Tidak bisa baca notifications.properties: {}", e.getMessage());
        }
        return "";
    }

    /** Escape karakter khusus Telegram Markdown v1 sederhana. */
    private String escapeMd(String text) {
        if (text == null) return "-";
        return text.replace("_", "\\_").replace("*", "\\*").replace("`", "\\`");
    }
}
