package com.firesentry.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.firesentry.config.AppContext;
import com.firesentry.dao.FireReportDAO;
import com.firesentry.model.FireReport;
import com.firesentry.model.Permission;
import com.firesentry.model.ReportStatus;
import com.firesentry.service.RiskCalculator;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

public class RestApiServer {

    private static final Logger log = LoggerFactory.getLogger(RestApiServer.class);
    private static RestApiServer instance;

    private HttpServer server;
    private final FireReportDAO reportDAO = new FireReportDAO();
    private final ObjectMapper mapper = new ObjectMapper();
    private final int port;
    private String apiKey = "";

    public RestApiServer(int port) {
        this.port = port;
    }

    public static synchronized RestApiServer getInstance(int port) {
        if (instance == null) {
            instance = new RestApiServer(port);
        }
        return instance;
    }

    public void setApiKey(String key) {
        this.apiKey = key;
        log.info("API Key authentication diaktifkan");
    }

    public void start() {
        if (server != null) return;
        // Coba port utama, fallback ke port+1, port+2 jika sudah dipakai
        int tryPort = port;
        for (int attempt = 0; attempt < 5; attempt++) {
            try {
                server = HttpServer.create(new InetSocketAddress(tryPort), 0);
                server.createContext("/api/health", new HealthHandler());
                server.createContext("/api/reports", new AuthHandler(new ReportsHandler()));
                server.setExecutor(Executors.newFixedThreadPool(4));
                server.start();
                log.info("REST API berjalan di http://localhost:{}", tryPort);
                return;
            } catch (java.net.BindException ex) {
                log.warn("Port {} sudah dipakai, mencoba port {}...", tryPort, tryPort + 1);
                tryPort++;
            } catch (IOException ex) {
                log.error("Gagal memulai REST API: {}", ex.getMessage(), ex);
                return;
            }
        }
        log.error("Tidak bisa menemukan port tersedia (dicoba {}-{}). REST API tidak aktif.", port, tryPort - 1);
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
    }

    public boolean isRunning() {
        return server != null;
    }

    public int getPort() {
        // Kembalikan port aktual yang sedang digunakan (mungkin berbeda dari port awal jika fallback)
        if (server != null) {
            return server.getAddress().getPort();
        }
        return port;
    }

    private class AuthHandler implements HttpHandler {
        private final HttpHandler next;

        AuthHandler(HttpHandler next) {
            this.next = next;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (apiKey.isEmpty()) {
                next.handle(exchange);
                return;
            }
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                next.handle(exchange);
                return;
            }
            String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
            if (authHeader == null || !authHeader.equals("Bearer " + apiKey)) {
                sendJson(exchange, 401, mapper.writeValueAsString(Map.of("error", "Unauthorized")));
                return;
            }
            next.handle(exchange);
        }
    }

    private void sendJson(HttpExchange exchange, int code, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private class HealthHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            sendJson(exchange, 200, mapper.writeValueAsString(Map.of(
                    "status", "ok",
                    "service", "Fire Sentry API",
                    "version", "2.0.0",
                    "port", port,
                    "auth_enabled", !apiKey.isEmpty()
            )));
        }
    }

    private class ReportsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            try {
                String method = exchange.getRequestMethod();
                String path = exchange.getRequestURI().getPath();

                if ("OPTIONS".equalsIgnoreCase(method)) {
                    exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
                    exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization");
                    exchange.sendResponseHeaders(204, -1);
                    return;
                }

                if ("GET".equalsIgnoreCase(method) && "/api/reports".equals(path)) {
                    handleList(exchange);
                } else if ("GET".equalsIgnoreCase(method) && path.matches("/api/reports/\\d+")) {
                    handleGetOne(exchange, path);
                } else if ("POST".equalsIgnoreCase(method) && "/api/reports".equals(path)) {
                    handleCreate(exchange);
                } else if ("PUT".equalsIgnoreCase(method) && path.matches("/api/reports/\\d+/status")) {
                    handleUpdateStatus(exchange, path);
                } else if ("DELETE".equalsIgnoreCase(method) && path.matches("/api/reports/\\d+")) {
                    handleDelete(exchange, path);
                } else {
                    sendJson(exchange, 404, mapper.writeValueAsString(Map.of("error", "Endpoint tidak ditemukan")));
                }
            } catch (Exception ex) {
                log.error("API error: {}", ex.getMessage(), ex);
                sendJson(exchange, 500, mapper.writeValueAsString(Map.of("error", ex.getMessage())));
            }
        }

        @SuppressWarnings("unchecked")
        private void handleCreate(HttpExchange exchange) throws Exception {
            Map<String, Object> body = mapper.readValue(readBody(exchange), Map.class);
            String location = body.getOrDefault("location", "").toString().trim();
            if (location.isEmpty()) {
                sendJson(exchange, 400, mapper.writeValueAsString(Map.of("error", "location wajib diisi")));
                return;
            }

            int reporterId = body.containsKey("reporter_id") ? ((Number) body.get("reporter_id")).intValue() : 1;
            String severity = body.getOrDefault("severity_level", "Ringan").toString();
            BigDecimal loss = new BigDecimal(body.getOrDefault("estimated_loss", "0").toString());
            int frequency = reportDAO.countReportsByLocation(location);
            int score = RiskCalculator.calculateScore(severity, loss, frequency);

            FireReport report = new FireReport();
            report.setLocation(location);
            report.setReportDate(LocalDateTime.now());
            report.setReporterId(reporterId);
            report.setFireCause(body.getOrDefault("fire_cause", "").toString());
            report.setSeverityLevel(severity);
            report.setEstimatedLoss(loss);
            report.setDescription(body.getOrDefault("description", "").toString());
            report.setRiskScore(score);
            report.setRiskLevel(RiskCalculator.getRiskLevel(score));
            report.setStatus(ReportStatus.BARU);

            if (body.containsKey("latitude")) {
                report.setLatitude(((Number) body.get("latitude")).doubleValue());
            }
            if (body.containsKey("longitude")) {
                report.setLongitude(((Number) body.get("longitude")).doubleValue());
            }

            int id = reportDAO.addReport(report);
            report.setId(id);
            sendJson(exchange, 201, mapper.writeValueAsString(reportToMap(report)));
        }

        private void handleList(HttpExchange exchange) throws Exception {
            // Pagination via ?page=0&size=20 (default: page 0, size 50)
            String query = exchange.getRequestURI().getQuery();
            int page = 0;
            int size = 50;
            if (query != null) {
                for (String param : query.split("&")) {
                    String[] kv = param.split("=", 2);
                    if (kv.length == 2) {
                        try {
                            if ("page".equals(kv[0])) page = Math.max(0, Integer.parseInt(kv[1]));
                            if ("size".equals(kv[0])) size = Math.min(200, Math.max(1, Integer.parseInt(kv[1])));
                        } catch (NumberFormatException ignored) { }
                    }
                }
            }
            int offset = page * size;
            com.firesentry.model.ReportFilter filter = new com.firesentry.model.ReportFilter();
            List<FireReport> reports = reportDAO.searchReportsPaged(filter, size, offset);
            int total = reportDAO.countReports(filter);
            Map<String, Object> result = new java.util.LinkedHashMap<>();
            result.put("page", page);
            result.put("size", size);
            result.put("total", total);
            result.put("totalPages", (int) Math.ceil((double) total / size));
            result.put("data", reports.stream().map(this::reportToMap).toList());
            sendJson(exchange, 200, mapper.writeValueAsString(result));
        }

        private void handleGetOne(HttpExchange exchange, String path) throws Exception {
            int id = Integer.parseInt(path.substring(path.lastIndexOf('/') + 1));
            FireReport report = reportDAO.getReportById(id);
            if (report == null) {
                sendJson(exchange, 404, mapper.writeValueAsString(Map.of("error", "Laporan tidak ditemukan")));
            } else {
                sendJson(exchange, 200, mapper.writeValueAsString(reportToMap(report)));
            }
        }

        private void handleUpdateStatus(HttpExchange exchange, String path) throws Exception {
            if (!AppContext.hasPermission(Permission.UPDATE_REPORT_STATUS)) {
                sendJson(exchange, 403, mapper.writeValueAsString(Map.of("error", "Akses ditolak")));
                return;
            }
            String[] parts = path.split("/");
            int id = Integer.parseInt(parts[3]);
            String query = exchange.getRequestURI().getQuery();
            String status = ReportStatus.DIPROSES;
            if (query != null && query.contains("status=")) {
                status = query.split("status=")[1].split("&")[0];
            }
            reportDAO.updateStatus(id, status);
            FireReport updated = reportDAO.getReportById(id);
            sendJson(exchange, 200, mapper.writeValueAsString(reportToMap(updated)));
        }

        private void handleDelete(HttpExchange exchange, String path) throws Exception {
            int id = Integer.parseInt(path.substring(path.lastIndexOf('/') + 1));
            FireReport report = reportDAO.getReportById(id);
            if (report == null) {
                sendJson(exchange, 404, mapper.writeValueAsString(Map.of("error", "Laporan tidak ditemukan")));
                return;
            }
            reportDAO.deleteReport(id);
            sendJson(exchange, 200, mapper.writeValueAsString(Map.of("success", true, "id", id)));
        }

        private Map<String, Object> reportToMap(FireReport r) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", r.getId());
            map.put("location", r.getLocation());
            map.put("report_date", r.getReportDate() != null ? r.getReportDate().toString() : null);
            map.put("reporter_id", r.getReporterId());
            map.put("reporter_name", r.getReporterName());
            map.put("fire_cause", r.getFireCause());
            map.put("severity_level", r.getSeverityLevel());
            map.put("estimated_loss", r.getEstimatedLoss());
            map.put("description", r.getDescription());
            map.put("risk_score", r.getRiskScore());
            map.put("risk_level", r.getRiskLevel());
            map.put("status", r.getStatus());
            map.put("latitude", r.getLatitude());
            map.put("longitude", r.getLongitude());
            map.put("photo_path", r.getPhotoPath());
            return map;
        }

        private String readBody(HttpExchange exchange) throws IOException {
            try (InputStream in = exchange.getRequestBody()) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
    }
}
