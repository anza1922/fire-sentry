package com.firesentry.service;

import com.firesentry.dao.FireReportDAO;
import com.firesentry.model.FireReport;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Service untuk memproses callback dari tombol inline keyboard Telegram.
 * 
 * Polling getUpdates API untuk menerima callback_query saat user klik tombol.
 * Callback format: verify_123, process_123, resolve_123, location_123
 */
public class TelegramCallbackService {

    private static final Logger log = LoggerFactory.getLogger(TelegramCallbackService.class);
    private static final String API_BASE = "https://api.telegram.org/bot";
    private static final int POLL_INTERVAL_SECONDS = 5;

    private final FireReportDAO reportDAO = new FireReportDAO();
    private ScheduledExecutorService scheduler;
    private long lastUpdateOffset = 0L;

    public TelegramCallbackService() {
    }

    public void start() {
        if (scheduler != null && !scheduler.isShutdown()) {
            log.warn("TelegramCallbackService sudah berjalan");
            return;
        }

        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "telegram-callback");
            t.setDaemon(true);
            return t;
        });

        scheduler.scheduleAtFixedRate(this::pollUpdates, 0, POLL_INTERVAL_SECONDS, TimeUnit.SECONDS);
        log.info("TelegramCallbackService dimulai (polling interval: {}s)", POLL_INTERVAL_SECONDS);
    }

    public void stop() {
        if (scheduler != null) {
            scheduler.shutdownNow();
            scheduler = null;
            log.info("TelegramCallbackService dihentikan");
        }
    }

    private void pollUpdates() {
        String token = getConfig("TELEGRAM_BOT_TOKEN");
        if (token.isEmpty()) {
            return;
        }

        try (CloseableHttpClient client = HttpClients.createDefault()) {
            String url = API_BASE + token + "/getUpdates?offset=" + lastUpdateOffset + "&timeout=10";
            HttpGet get = new HttpGet(url);

            String response = client.execute(get, httpResponse -> {
                int status = httpResponse.getStatusLine().getStatusCode();
                if (status == 200) {
                    return new String(
                            httpResponse.getEntity().getContent().readAllBytes(),
                            StandardCharsets.UTF_8);
                } else {
                    log.warn("Telegram getUpdates error {}", status);
                    return null;
                }
            });

            if (response != null && !response.isEmpty()) {
                processUpdates(response);
            }
        } catch (Exception e) {
            log.debug("Polling Telegram gagal: {}", e.getMessage());
        }
    }

    private void processUpdates(String jsonResponse) {
        // Parse JSON response sederhana untuk callback_query
        // Format: {"ok":true,"result":[{"update_id":123,"callback_query":{"id":"abc","from":{...},"message":{...},"data":"verify_123"}}]}

        try {
            // Cari callback_query_id dan callback data
            java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(
                    "\"callback_query\"\\s*:\\s*\\{[^}]*\"id\"\\s*:\\s*\"([^\"]+)\".*?\"data\"\\s*:\\s*\"([^\"]+)\"");
            java.util.regex.Matcher matcher = pattern.matcher(jsonResponse);

            while (matcher.find()) {
                String callbackQueryId = matcher.group(1);
                String callbackData = matcher.group(2);
                handleCallback(callbackQueryId, callbackData);
            }

            // Update offset untuk menghindari duplikat
            java.util.regex.Pattern offsetPattern = java.util.regex.Pattern.compile("\"update_id\"\\s*:\\s*(\\d+)");
            java.util.regex.Matcher offsetMatcher = offsetPattern.matcher(jsonResponse);
            long maxId = lastUpdateOffset;
            while (offsetMatcher.find()) {
                long id = Long.parseLong(offsetMatcher.group(1));
                if (id >= maxId) {
                    maxId = id + 1;
                }
            }
            if (maxId > lastUpdateOffset) {
                lastUpdateOffset = maxId;
            }
        } catch (Exception e) {
            log.error("Gagal parse response Telegram: {}", e.getMessage());
        }
    }

    private void handleCallback(String callbackQueryId, String callbackData) {
        log.info("Menerima callback Telegram: {} (query_id: {})", callbackData, callbackQueryId);

        // Acknowledge callback immediately to stop loading
        answerCallbackQuery(callbackQueryId);

        String[] parts = callbackData.split("_");
        if (parts.length != 2) {
            log.warn("Format callback tidak valid: {}", callbackData);
            return;
        }

        String action = parts[0];
        int reportId;
        try {
            reportId = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            log.warn("Report ID tidak valid: {}", parts[1]);
            return;
        }

        try {
            FireReport report = reportDAO.getReportById(reportId);
            if (report == null) {
                log.warn("Laporan #{} tidak ditemukan", reportId);
                return;
            }

            String token = getConfig("TELEGRAM_BOT_TOKEN");
            String chatId = getConfig("TELEGRAM_CHAT_ID");

            switch (action) {
                case "verify":
                    reportDAO.updateStatus(reportId, "VERIFIED", 0);
                    sendAnswerCallback(token, chatId, "✅ Laporan #" + reportId + " berhasil diverifikasi");
                    break;

                case "process":
                    reportDAO.updateStatus(reportId, "DIPROSES", 0);
                    sendAnswerCallback(token, chatId, "🔄 Laporan #" + reportId + " sedang diproses");
                    break;

                case "resolve":
                    reportDAO.updateStatus(reportId, "SELESAI", 0);
                    sendAnswerCallback(token, chatId, "✅ Laporan #" + reportId + " telah diselesaikan");
                    break;

                case "location":
                    if (report.getLatitude() != null && report.getLongitude() != null) {
                        String mapsUrl = String.format("https://maps.google.com/?q=%.6f,%.6f",
                                report.getLatitude(), report.getLongitude());
                        sendAnswerCallback(token, chatId, "📍 Lokasi: " + mapsUrl);
                    } else {
                        sendAnswerCallback(token, chatId, "❌ Koordinat GPS tidak tersedia untuk laporan #" + reportId);
                    }
                    break;

                default:
                    log.warn("Action tidak dikenal: {}", action);
            }
        } catch (SQLException e) {
            log.error("Gagal update laporan #{}: {}", reportId, e.getMessage());
        }
    }

    private void answerCallbackQuery(String callbackQueryId) {
        try (CloseableHttpClient client = HttpClients.createDefault()) {
            String token = getConfig("TELEGRAM_BOT_TOKEN");
            if (token.isEmpty()) return;

            String url = API_BASE + token + "/answerCallbackQuery";
            String json = String.format("{\"callback_query_id\":\"%s\"}", callbackQueryId);

            org.apache.http.client.methods.HttpPost post = new org.apache.http.client.methods.HttpPost(url);
            post.setHeader("Content-Type", "application/json; charset=UTF-8");
            post.setEntity(new org.apache.http.entity.StringEntity(json, StandardCharsets.UTF_8));

            client.execute(post);
        } catch (Exception e) {
            log.error("Gagal answer callback query: {}", e.getMessage());
        }
    }

    private void sendAnswerCallback(String token, String chatId, String text) {
        // Kirim pesan biasa ke chat (karena answerCallbackQuery butuh callback_query_id)
        // Untuk simplifikasi, kita kirim pesan baru ke chat
        try (CloseableHttpClient client = HttpClients.createDefault()) {
            if (chatId.isEmpty()) return;

            String url = API_BASE + token + "/sendMessage";
            String json = String.format(
                    "{\"chat_id\":\"%s\",\"text\":\"%s\",\"parse_mode\":\"Markdown\"}",
                    chatId, text.replace("\"", "\\\""));

            org.apache.http.client.methods.HttpPost post = new org.apache.http.client.methods.HttpPost(url);
            post.setHeader("Content-Type", "application/json; charset=UTF-8");
            post.setEntity(new org.apache.http.entity.StringEntity(json, StandardCharsets.UTF_8));

            client.execute(post);
        } catch (Exception e) {
            log.error("Gagal kirim jawaban callback: {}", e.getMessage());
        }
    }

    private String getConfig(String key) {
        String val = System.getenv(key);
        if (val != null && !val.isEmpty()) return val;

        val = System.getProperty(key);
        if (val != null && !val.isEmpty()) return val;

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
                    System.setProperty(key, val);
                    return val;
                }
            }
        } catch (Exception e) {
            log.debug("Tidak bisa baca notifications.properties: {}", e.getMessage());
        }
        return "";
    }
}
