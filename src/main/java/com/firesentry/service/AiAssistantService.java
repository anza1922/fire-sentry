package com.firesentry.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.firesentry.dao.FireReportDAO;
import com.firesentry.model.FireReport;
import com.firesentry.model.Hotspot;
import com.firesentry.model.ReportFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Service yang menghubungkan Fire Sentry ke Groq API (menggunakan model Llama 3).
 * <p>
 * Cara kerja:
 * 1. Sebelum mengirim pesan pengguna, service mengambil ringkasan data
 *    laporan terbaru dari database sebagai konteks (RAG sederhana).
 * 2. Pesan sistem menjelaskan peran AI sebagai analis risiko kebakaran.
 * 3. Seluruh riwayat percakapan dikirim ulang setiap request (stateless).
 * </p>
 */
public class AiAssistantService {

    private static final Logger log = LoggerFactory.getLogger(AiAssistantService.class);

    // URL Groq API
    private static final String GROQ_URL = "https://api.groq.com/openai/v1/chat/completions";
    private static final String MODEL_NAME = "llama-3.1-8b-instant";

    private static final int TIMEOUT_SECONDS = 30;
    private static final int MAX_HISTORY    = 20; // pasang percakapan (user+assistant)

    private final String apiKey;
    private final HttpClient httpClient;
    private final ObjectMapper mapper;
    private final FireReportDAO reportDAO;
    private final PredictiveAnalyticsService predictiveService;

    /** Riwayat percakapan: {role, text} */
    private final List<ChatMessage> history = new ArrayList<>();

    public AiAssistantService(String apiKey) {
        this.apiKey   = apiKey;
        this.mapper   = new ObjectMapper();
        this.reportDAO = new FireReportDAO();
        this.predictiveService = new PredictiveAnalyticsService();
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(TIMEOUT_SECONDS))
                .build();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Public API
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Kirim pesan pengguna ke Gemini dan kembalikan jawaban teks.
     * Method ini blocking — panggil dari thread terpisah (SwingWorker).
     *
     * @param userMessage pesan dari pengguna
     * @return jawaban dari AI
     * @throws IOException           jika jaringan gagal
     * @throws InterruptedException  jika thread diinterrupt
     */
    public String chat(String userMessage) throws IOException, InterruptedException {
        // Tambahkan pesan user ke riwayat
        history.add(new ChatMessage("user", userMessage));
        if (history.size() > MAX_HISTORY * 2) {
            // Hapus pasangan paling lama agar tidak terlalu panjang
            history.remove(0);
            history.remove(0);
        }

        // Bangun JSON request
        String requestBody = buildRequest(userMessage);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(GROQ_URL))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .timeout(Duration.ofSeconds(TIMEOUT_SECONDS))
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        HttpResponse<String> response = httpClient.send(request,
                HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            String errorBody = response.body();
            log.error("Groq API error {}: {}", response.statusCode(), errorBody);
            throw new IOException("Groq API error " + response.statusCode() + ": " + errorBody);
        }

        String answer = parseResponse(response.body());

        // Tambahkan jawaban AI ke riwayat
        history.add(new ChatMessage("assistant", answer));
        return answer;
    }

    /** Hapus riwayat percakapan (mulai sesi baru). */
    public void clearHistory() {
        history.clear();
    }

    /** Apakah API key sudah dikonfigurasi? */
    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank() && !apiKey.equals("GANTI_DENGAN_API_KEY_ANDA");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Private helpers
    // ─────────────────────────────────────────────────────────────────────────

    private String buildRequest(String latestUserMessage) throws IOException {
        ObjectNode root = mapper.createObjectNode();
        root.put("model", MODEL_NAME);
        root.put("temperature", 0.7);

        ArrayNode messages = root.putArray("messages");

        // System instruction
        ObjectNode sysTurn = messages.addObject();
        sysTurn.put("role", "system");
        sysTurn.put("content", buildSystemPrompt());

        // History (termasuk user message terbaru)
        for (ChatMessage msg : history) {
            ObjectNode turn = messages.addObject();
            turn.put("role", msg.role());
            turn.put("content", msg.text());
        }

        return mapper.writeValueAsString(root);
    }

    /**
     * Bangun system prompt + konteks data terkini dari database.
     */
    private String buildSystemPrompt() {
        StringBuilder sb = new StringBuilder();
        sb.append("""
                Kamu adalah ARIA (Analytic Risk Intelligence Assistant), asisten AI cerdas \
                untuk sistem Fire Sentry — sistem pelaporan dan analisis risiko kebakaran. \
                Kamu ahli dalam analisis risiko kebakaran, keselamatan, dan manajemen bencana.

                PERAN DAN TUGAS:
                - Bantu admin dan petugas memahami data laporan kebakaran
                - Analisis pola risiko berdasarkan lokasi, waktu, dan penyebab
                - Berikan rekomendasi tindakan pencegahan dan penanganan
                - Buat ringkasan laporan yang mudah dipahami
                - Jawab pertanyaan seputar protokol keselamatan kebakaran
                - Beri saran prioritas penanganan kasus kritis

                GAYA KOMUNIKASI:
                - Gunakan Bahasa Indonesia yang profesional namun ramah
                - Berikan jawaban terstruktur dengan poin-poin bila perlu
                - Selalu sertakan rekomendasi tindak lanjut yang praktis
                - Bila tidak ada data, jelaskan dengan jujur

                """);

        // Tambahkan konteks data dari database
        try {
            String context = fetchDatabaseContext();
            if (!context.isEmpty()) {
                sb.append("DATA TERKINI DARI SISTEM (per ").append(
                        LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))).append("):\n");
                sb.append(context);
            }
        } catch (Exception e) {
            log.warn("Gagal mengambil konteks database: {}", e.getMessage());
            sb.append("\n[Catatan: Data realtime tidak tersedia saat ini]\n");
        }

        return sb.toString();
    }

    /**
     * Ambil ringkasan data dari database sebagai konteks untuk AI.
     * Ini adalah teknik RAG (Retrieval Augmented Generation) sederhana.
     */
    private String fetchDatabaseContext() throws SQLException {
        StringBuilder ctx = new StringBuilder();

        // Statistik umum
        int total = reportDAO.getTotalReports();
        int bulanIni = reportDAO.getReportsThisMonth();
        double avgScore = reportDAO.getAverageRiskScore();

        ctx.append(String.format(
                "- Total laporan kebakaran: %d\n- Laporan bulan ini: %d\n- Rata-rata skor risiko: %.1f/100\n\n",
                total, bulanIni, avgScore));

        // Distribusi risk level
        int[] dist = reportDAO.countByRiskLevel();
        ctx.append(String.format(
                "DISTRIBUSI RISIKO:\n- RENDAH: %d | SEDANG: %d | TINGGI: %d | SANGAT TINGGI: %d\n\n",
                dist[0], dist[1], dist[2], dist[3]));

        // Top lokasi rawan
        List<Object[]> topLoc = reportDAO.getTopRiskLocations(5);
        if (!topLoc.isEmpty()) {
            ctx.append("5 LOKASI PALING RAWAN (rata-rata skor tertinggi):\n");
            int rank = 1;
            for (Object[] row : topLoc) {
                ctx.append(String.format("  %d. %s — %d laporan, skor rata-rata %.1f\n",
                        rank++, row[0], row[1], row[2]));
            }
            ctx.append("\n");
        }

        // 5 laporan terbaru
        ReportFilter recentFilter = new ReportFilter();
        List<FireReport> recent = reportDAO.searchReportsPaged(recentFilter, 5, 0);
        if (!recent.isEmpty()) {
            ctx.append("5 LAPORAN TERBARU:\n");
            for (FireReport r : recent) {
                String date = r.getReportDate() != null
                        ? r.getReportDate().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                        : "-";
                ctx.append(String.format("  - [%s] %s | %s | Risiko: %s | Status: %s\n",
                        date, r.getLocation(), r.getSeverityLevel(),
                        r.getRiskLevel(), r.getStatus()));
            }
            ctx.append("\n");
        }

        // Laporan kritis belum ditangani
        List<FireReport> critical = reportDAO.getCriticalNewReports();
        if (!critical.isEmpty()) {
            ctx.append(String.format("⚠ PERINGATAN: %d laporan SANGAT TINGGI belum ditangani!\n", critical.size()));
            for (FireReport r : critical) {
                ctx.append(String.format("  → [ID:%d] %s (Skor: %d)\n",
                        r.getId(), r.getLocation(), r.getRiskScore()));
            }
        }

        // Predictive Analytics Data
        try {
            ctx.append("\nANALISIS PREDIKTIF:\n");

            // Top hotspots
            List<Hotspot> hotspots = predictiveService.detectHotspots();
            if (!hotspots.isEmpty()) {
                ctx.append("Top 5 Hotspot Area Rawan:\n");
                for (int i = 0; i < Math.min(5, hotspots.size()); i++) {
                    Hotspot h = hotspots.get(i);
                    ctx.append(String.format("  %d. %s — Level: %s, Skor: %.1f, %d kejadian\n",
                            i + 1, h.getLocation(), h.getHotspotLevel(), h.getHotspotScore(), h.getIncidentCount()));
                }
            }

            // Early warnings
            List<String> warnings = predictiveService.generateEarlyWarnings();
            if (!warnings.isEmpty()) {
                ctx.append("\nPeringatan Dini:\n");
                for (String warning : warnings) {
                    ctx.append("  ").append(warning).append("\n");
                }
            }

            // High risk months
            int[] highRiskMonths = predictiveService.getHighRiskMonths();
            if (highRiskMonths.length > 0) {
                ctx.append("\nBulan dengan Risiko Tinggi (berdasarkan pola musiman): ");
                for (int i = 0; i < highRiskMonths.length; i++) {
                    String[] monthNames = {"", "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
                            "Jul", "Agu", "Sep", "Okt", "Nov", "Des"};
                    ctx.append(monthNames[highRiskMonths[i]]);
                    if (i < highRiskMonths.length - 1) ctx.append(", ");
                }
                ctx.append("\n");
            }
        } catch (Exception e) {
            log.warn("Gagal mengambil data prediktif: {}", e.getMessage());
        }

        return ctx.toString();
    }

    private String parseResponse(String json) throws IOException {
        JsonNode root = mapper.readTree(json);
        try {
            return root.path("choices")
                    .get(0)
                    .path("message")
                    .path("content")
                    .asText("Maaf, saya tidak dapat memberikan respons saat ini.");
        } catch (Exception e) {
            log.error("Gagal parse respons Groq: {}", json);
            throw new IOException("Format respons API tidak dikenali");
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Inner record
    // ─────────────────────────────────────────────────────────────────────────

    private record ChatMessage(String role, String text) {
    }
}
