package com.firesentry.dao;

import com.firesentry.config.DatabaseConnection;
import com.firesentry.model.FireReport;
import com.firesentry.model.ReportFilter;
import com.firesentry.model.ReportStatus;

import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class FireReportDAO {

    /**
     * Kembalikan koneksi database.
     * Di-override oleh subclass test untuk menggunakan H2 in-memory.
     */
    protected Connection getConn() throws SQLException {
        return DatabaseConnection.getConnection();
    }

    public int addReport(FireReport r) throws SQLException {
        String sql = "INSERT INTO fire_reports " +
                "(location, report_date, reporter_id, fire_cause, severity_level, " +
                "estimated_loss, description, risk_score, risk_level, status, latitude, longitude, photo_path) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, r.getLocation());
            ps.setTimestamp(2, Timestamp.valueOf(r.getReportDate()));
            ps.setInt(3, r.getReporterId());
            ps.setString(4, r.getFireCause());
            ps.setString(5, r.getSeverityLevel());
            ps.setBigDecimal(6, r.getEstimatedLoss());
            ps.setString(7, r.getDescription());
            ps.setInt(8, r.getRiskScore());
            ps.setString(9, r.getRiskLevel());
            ps.setString(10, r.getStatus());
            setDoubleOrNull(ps, 11, r.getLatitude());
            setDoubleOrNull(ps, 12, r.getLongitude());
            ps.setString(13, r.getPhotoPath());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        return -1;
    }

    /**
     * Pencarian laporan dengan limit/offset untuk pagination.
     */
    public List<FireReport> searchReportsPaged(ReportFilter filter, int limit, int offset) throws SQLException {
        List<FireReport> reports = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT f.*, u.full_name AS reporter_name FROM fire_reports f " +
                "JOIN users u ON f.reporter_id = u.id WHERE 1=1 ");

        List<Object> params = new ArrayList<>();
        appendFilterClauses(sql, params, filter);
        sql.append("ORDER BY f.report_date DESC LIMIT ? OFFSET ?");
        params.add(limit);
        params.add(offset);

        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) reports.add(mapRow(rs));
            }
        }
        return reports;
    }

    /** Hitung total laporan yang cocok dengan filter (untuk pagination). */
    public int countReports(ReportFilter filter) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) FROM fire_reports f " +
                "JOIN users u ON f.reporter_id = u.id WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        appendFilterClauses(sql, params, filter);

        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /** Klausa WHERE yang dipakai bersama oleh searchReports, searchReportsPaged, countReports. */
    private void appendFilterClauses(StringBuilder sql, List<Object> params, ReportFilter filter) {
        if (filter.getReporterId() != null) {
            sql.append("AND f.reporter_id = ? ");
            params.add(filter.getReporterId());
        }
        if (filter.hasKeyword()) {
            sql.append("AND (f.location LIKE ? OR f.fire_cause LIKE ? OR f.description LIKE ? OR u.full_name LIKE ?) ");
            String like = "%" + filter.getKeyword().trim() + "%";
            params.add(like); params.add(like); params.add(like); params.add(like);
        }
        if (filter.hasRiskFilter()) {
            sql.append("AND f.risk_level = ? ");
            params.add(filter.getRiskLevel());
        }
        if (filter.hasStatusFilter()) {
            sql.append("AND f.status = ? ");
            params.add(filter.getStatus());
        }
        if (filter.hasDateFrom()) {
            sql.append("AND f.report_date >= ? ");
            params.add(java.sql.Timestamp.valueOf(filter.getDateFrom().atStartOfDay()));
        }
        if (filter.hasDateTo()) {
            sql.append("AND f.report_date < ? ");
            params.add(java.sql.Timestamp.valueOf(filter.getDateTo().plusDays(1).atStartOfDay()));
        }
        if (filter.hasLossMin()) {
            sql.append("AND f.estimated_loss >= ? ");
            params.add(filter.getLossMin());
        }
        if (filter.hasLossMax()) {
            sql.append("AND f.estimated_loss <= ? ");
            params.add(filter.getLossMax());
        }
    }

    public List<FireReport> getAllReports() throws SQLException {
        return searchReports(new ReportFilter());
    }

    public List<FireReport> getReportsByReporter(int reporterId) throws SQLException {
        ReportFilter filter = new ReportFilter();
        filter.setReporterId(reporterId);
        return searchReports(filter);
    }

    public List<FireReport> searchReports(ReportFilter filter) throws SQLException {
        List<FireReport> reports = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT f.*, u.full_name AS reporter_name FROM fire_reports f " +
                "JOIN users u ON f.reporter_id = u.id WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        appendFilterClauses(sql, params, filter);
        sql.append("ORDER BY f.report_date DESC");

        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    reports.add(mapRow(rs));
                }
            }
        }
        return reports;
    }

    public FireReport getReportById(int id) throws SQLException {
        String sql = "SELECT f.*, u.full_name AS reporter_name FROM fire_reports f " +
                "JOIN users u ON f.reporter_id = u.id WHERE f.id = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public void updateStatus(int reportId, String status) throws SQLException {
        int userId = com.firesentry.config.AppContext.getCurrentUser() != null
                ? com.firesentry.config.AppContext.getCurrentUser().getId() : 0;
        updateStatus(reportId, status, userId);
    }

    /**
     * Update status laporan dengan user ID tertentu (untuk Telegram callback).
     */
    public void updateStatus(int reportId, String status, int userId) throws SQLException {
        String sql = "UPDATE fire_reports SET status = ?, status_updated_at = NOW()" +
                ", verified_at = CASE WHEN ? = 'DIPROSES' AND verified_at IS NULL THEN NOW() ELSE verified_at END" +
                ", verified_by = CASE WHEN ? = 'DIPROSES' AND verified_by IS NULL THEN ? ELSE verified_by END" +
                ", resolved_at = CASE WHEN ? = 'SELESAI' AND resolved_at IS NULL THEN NOW() ELSE resolved_at END" +
                ", resolved_by = CASE WHEN ? = 'SELESAI' AND resolved_by IS NULL THEN ? ELSE resolved_by END" +
                " WHERE id = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, status);
            ps.setString(3, status);
            ps.setInt(4, userId);
            ps.setString(5, status);
            ps.setString(6, status);
            ps.setInt(7, userId);
            ps.setInt(8, reportId);
            ps.executeUpdate();
        }
    }

    /**
     * Update isi laporan (lokasi, penyebab, keparahan, kerugian, deskripsi, koordinat).
     * Skor dan level risiko dihitung ulang otomatis.
     */
    public void updateReport(FireReport r) throws SQLException {
        String sql = "UPDATE fire_reports SET location=?, fire_cause=?, severity_level=?, " +
                "estimated_loss=?, description=?, risk_score=?, risk_level=?, " +
                "latitude=?, longitude=? WHERE id=?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, r.getLocation());
            ps.setString(2, r.getFireCause());
            ps.setString(3, r.getSeverityLevel());
            ps.setBigDecimal(4, r.getEstimatedLoss());
            ps.setString(5, r.getDescription());
            ps.setInt(6, r.getRiskScore());
            ps.setString(7, r.getRiskLevel());
            setDoubleOrNull(ps, 8, r.getLatitude());
            setDoubleOrNull(ps, 9, r.getLongitude());
            ps.setInt(10, r.getId());
            ps.executeUpdate();
        }
    }

    /**
     * Menghapus laporan kebakaran berdasarkan ID.
     * Hanya boleh dipanggil setelah pengecekan izin {@code Permission.DELETE_REPORT}.
     */
    public void deleteReport(int reportId) throws SQLException {
        String sql = "DELETE FROM fire_reports WHERE id = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, reportId);
            ps.executeUpdate();
            
            // Reset auto-increment jika tabel menjadi kosong
            if (getTotalReports() == 0) {
                resetAutoIncrement(conn);
            }
        }
    }

    /**
     * Reset auto-increment counter tabel fire_reports.
     * Digunakan setelah menghapus semua data agar ID mulai dari 1 lagi.
     */
    private void resetAutoIncrement(Connection conn) throws SQLException {
        String dbUrl = conn.getMetaData().getURL();
        
        try (Statement st = conn.createStatement()) {
            if (dbUrl.contains("sqlite")) {
                st.executeUpdate("DELETE FROM sqlite_sequence WHERE name='fire_reports'");
            } else if (dbUrl.contains("mysql")) {
                st.executeUpdate("ALTER TABLE fire_reports AUTO_INCREMENT = 1");
            }
        }
    }

    public void updatePhotoPath(int reportId, String photoPath) throws SQLException {
        String sql = "UPDATE fire_reports SET photo_path = ? WHERE id = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, photoPath);
            ps.setInt(2, reportId);
            ps.executeUpdate();
        }
    }

    public int countReportsByLocation(String location) throws SQLException {
        String sql = "SELECT COUNT(*) AS total FROM fire_reports WHERE location = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, location);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("total") : 0;
            }
        }
    }

    public int[] countByRiskLevel() throws SQLException {
        int[] counts = new int[4];
        String sql = "SELECT risk_level, COUNT(*) AS total FROM fire_reports GROUP BY risk_level";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String level = rs.getString("risk_level");
                int total = rs.getInt("total");
                if (level == null) continue;
                switch (level) {
                    case "RENDAH" -> counts[0] = total;
                    case "SEDANG" -> counts[1] = total;
                    case "TINGGI" -> counts[2] = total;
                    case "SANGAT TINGGI" -> counts[3] = total;
                    default -> { }
                }
            }
        }
        return counts;
    }

    public List<Object[]> getTopRiskLocations(int limit) throws SQLException {
        List<Object[]> result = new ArrayList<>();
        String sql = "SELECT location, COUNT(*) AS jumlah_laporan, AVG(risk_score) AS rata_skor " +
                "FROM fire_reports GROUP BY location ORDER BY rata_skor DESC LIMIT ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new Object[]{
                            rs.getString("location"),
                            rs.getInt("jumlah_laporan"),
                            rs.getDouble("rata_skor")
                    });
                }
            }
        }
        return result;
    }

    public int[] getMonthlyTrend(int months) throws SQLException {
        int[] counts = new int[months];
        String sql = "SELECT DATE_FORMAT(report_date, '%Y-%m') AS bulan, COUNT(*) AS total " +
                "FROM fire_reports WHERE report_date >= DATE_SUB(CURDATE(), INTERVAL ? MONTH) " +
                "GROUP BY bulan ORDER BY bulan ASC";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, months);
            try (ResultSet rs = ps.executeQuery()) {
                Map<String, Integer> map = new LinkedHashMap<>();
                while (rs.next()) {
                    map.put(rs.getString("bulan"), rs.getInt("total"));
                }
                int i = Math.max(0, months - map.size());
                for (int total : map.values()) {
                    if (i < months) {
                        counts[i++] = total;
                    }
                }
            }
        }
        return counts;
    }

    public List<String[]> getMonthlyTrendLabels(int months) throws SQLException {
        List<String[]> result = new ArrayList<>();
        String sql = "SELECT DATE_FORMAT(report_date, '%Y-%m') AS bulan, COUNT(*) AS total " +
                "FROM fire_reports WHERE report_date >= DATE_SUB(CURDATE(), INTERVAL ? MONTH) " +
                "GROUP BY bulan ORDER BY bulan ASC";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, months);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new String[]{rs.getString("bulan"), String.valueOf(rs.getInt("total"))});
                }
            }
        }
        return result;
    }

    public List<FireReport> getReportsWithCoordinates() throws SQLException {
        List<FireReport> reports = new ArrayList<>();
        String sql = "SELECT f.*, u.full_name AS reporter_name FROM fire_reports f " +
                "JOIN users u ON f.reporter_id = u.id " +
                "WHERE f.latitude IS NOT NULL AND f.longitude IS NOT NULL " +
                "ORDER BY f.report_date DESC";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                reports.add(mapRow(rs));
            }
        }
        return reports;
    }

    public List<FireReport> getCriticalNewReports() throws SQLException {
        List<FireReport> reports = new ArrayList<>();
        String sql = "SELECT f.*, u.full_name AS reporter_name FROM fire_reports f " +
                "JOIN users u ON f.reporter_id = u.id " +
                "WHERE f.risk_level = 'SANGAT TINGGI' AND f.status = ? " +
                "ORDER BY f.report_date DESC LIMIT 10";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ReportStatus.BARU);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    reports.add(mapRow(rs));
                }
            }
        }
        return reports;
    }

    private FireReport mapRow(ResultSet rs) throws SQLException {
        FireReport r = new FireReport();
        r.setId(rs.getInt("id"));
        r.setLocation(rs.getString("location"));
        r.setReportDate(rs.getTimestamp("report_date").toLocalDateTime());
        r.setReporterId(rs.getInt("reporter_id"));
        r.setReporterName(rs.getString("reporter_name"));
        r.setFireCause(rs.getString("fire_cause"));
        r.setSeverityLevel(rs.getString("severity_level"));
        r.setEstimatedLoss(rs.getBigDecimal("estimated_loss"));
        r.setDescription(rs.getString("description"));
        r.setRiskScore(rs.getInt("risk_score"));
        r.setRiskLevel(rs.getString("risk_level"));
        r.setStatus(rs.getString("status"));

        double lat = rs.getDouble("latitude");
        if (!rs.wasNull()) r.setLatitude(lat);
        double lng = rs.getDouble("longitude");
        if (!rs.wasNull()) r.setLongitude(lng);

        try {
            r.setPhotoPath(rs.getString("photo_path"));
        } catch (SQLException ignored) {
            // kolom belum ada sebelum migrasi
        }
        return r;
    }

    public List<String> getDistinctLocations(String query) throws SQLException {
        List<String> locs = new ArrayList<>();
        String sql = "SELECT DISTINCT location FROM fire_reports WHERE location LIKE ? ORDER BY location LIMIT 10";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "%" + query + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) locs.add(rs.getString("location"));
            }
        }
        return locs;
    }

    public List<String[]> getMonthlyReportCounts(int months) throws SQLException {
        List<String[]> result = new ArrayList<>();
        String sql = "SELECT DATE_FORMAT(report_date, '%Y-%m') AS bulan, COUNT(*) AS total " +
                "FROM fire_reports WHERE report_date >= DATE_SUB(CURDATE(), INTERVAL ? MONTH) " +
                "GROUP BY bulan ORDER BY bulan ASC";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, months);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next())
                    result.add(new String[]{rs.getString("bulan"), String.valueOf(rs.getInt("total"))});
            }
        }
        return result;
    }

    /** Distribusi penyebab kebakaran (top 8). */
    public List<Object[]> getCauseCounts(int limit) throws SQLException {
        List<Object[]> result = new ArrayList<>();
        String sql = "SELECT COALESCE(NULLIF(TRIM(fire_cause),''), 'Tidak diketahui') AS cause, " +
                "COUNT(*) AS total FROM fire_reports GROUP BY cause ORDER BY total DESC LIMIT ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next())
                    result.add(new Object[]{rs.getString("cause"), rs.getInt("total")});
            }
        }
        return result;
    }

    /** Distribusi tingkat keparahan. */
    public List<Object[]> getSeverityCounts() throws SQLException {
        List<Object[]> result = new ArrayList<>();
        String sql = "SELECT severity_level, COUNT(*) AS total FROM fire_reports " +
                "GROUP BY severity_level ORDER BY FIELD(severity_level,'Ringan','Sedang','Berat','Sangat Berat')";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next())
                result.add(new Object[]{rs.getString("severity_level"), rs.getInt("total")});
        }
        return result;
    }

    public int getTotalReports() throws SQLException {
        String sql = "SELECT COUNT(*) FROM fire_reports";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public int getReportsThisMonth() throws SQLException {
        String sql = "SELECT COUNT(*) FROM fire_reports WHERE MONTH(report_date) = MONTH(CURDATE()) AND YEAR(report_date) = YEAR(CURDATE())";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public double getAverageRiskScore() throws SQLException {
        String sql = "SELECT AVG(risk_score) FROM fire_reports";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getDouble(1) : 0;
        }
    }

    private void setDoubleOrNull(PreparedStatement ps, int index, Double value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.DOUBLE);
        } else {
            ps.setDouble(index, value);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Predictive Analytics Data Retrieval Methods
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Get historical fire reports by location for trend analysis.
     * Returns reports grouped by location with monthly counts.
     */
    public List<Object[]> getLocationHistory(String location, int monthsBack) throws SQLException {
        List<Object[]> result = new ArrayList<>();
        String sql = "SELECT DATE_FORMAT(report_date, '%Y-%m') AS month, " +
                "COUNT(*) AS count, AVG(risk_score) AS avg_risk " +
                "FROM fire_reports WHERE location = ? " +
                "AND report_date >= DATE_SUB(CURDATE(), INTERVAL ? MONTH) " +
                "GROUP BY month ORDER BY month ASC";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, location);
            ps.setInt(2, monthsBack);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new Object[]{
                            rs.getString("month"),
                            rs.getInt("count"),
                            rs.getDouble("avg_risk")
                    });
                }
            }
        }
        return result;
    }

    /**
     * Get seasonal patterns - fire counts by month across all years.
     */
    public int[] getSeasonalPattern() throws SQLException {
        int[] monthlyCounts = new int[12];
        String sql = "SELECT MONTH(report_date) AS month, COUNT(*) AS count " +
                "FROM fire_reports GROUP BY month ORDER BY month";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int month = rs.getInt("month") - 1; // 0-indexed
                monthlyCounts[month] = rs.getInt("count");
            }
        }
        return monthlyCounts;
    }

    /**
     * Get frequency data for all locations - count and avg risk score.
     */
    public List<Object[]> getAllLocationFrequency() throws SQLException {
        List<Object[]> result = new ArrayList<>();
        String sql = "SELECT location, COUNT(*) AS count, " +
                "AVG(risk_score) AS avg_risk, MAX(risk_score) AS max_risk, " +
                "MIN(report_date) AS first_report, MAX(report_date) AS last_report " +
                "FROM fire_reports GROUP BY location ORDER BY count DESC";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new Object[]{
                        rs.getString("location"),
                        rs.getInt("count"),
                        rs.getDouble("avg_risk"),
                        rs.getInt("max_risk"),
                        rs.getTimestamp("first_report"),
                        rs.getTimestamp("last_report")
                });
            }
        }
        return result;
    }

    /**
     * Get recent trend - compare last 30 days vs previous 30 days.
     */
    public double[] getRecentTrend() throws SQLException {
        double[] trend = new double[2]; // [current_period, previous_period]
        String sql = "SELECT " +
                "SUM(CASE WHEN report_date >= DATE_SUB(CURDATE(), INTERVAL 30 DAY) THEN 1 ELSE 0 END) AS current, " +
                "SUM(CASE WHEN report_date >= DATE_SUB(CURDATE(), INTERVAL 60 DAY) " +
                "AND report_date < DATE_SUB(CURDATE(), INTERVAL 30 DAY) THEN 1 ELSE 0 END) AS previous " +
                "FROM fire_reports";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                trend[0] = rs.getDouble("current");
                trend[1] = rs.getDouble("previous");
            }
        }
        return trend;
   }

    /**
     * Get cause distribution by location for targeted prevention.
     */
    public List<Object[]> getCausesByLocation(String location) throws SQLException {
        List<Object[]> result = new ArrayList<>();
        String sql = "SELECT COALESCE(NULLIF(TRIM(fire_cause),''), 'Tidak diketahui') AS cause, " +
                "COUNT(*) AS count, AVG(risk_score) AS avg_risk " +
                "FROM fire_reports WHERE location = ? " +
                "GROUP BY cause ORDER BY count DESC LIMIT 5";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, location);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new Object[]{
                            rs.getString("cause"),
                            rs.getInt("count"),
                            rs.getDouble("avg_risk")
                    });
                }
            }
        }
        return result;
    }

    /**
     * Get high-risk recurrence - locations with repeated high-risk incidents.
     */
    public List<Object[]> getHighRiskRecurrence(int minCount, int minRiskScore) throws SQLException {
        List<Object[]> result = new ArrayList<>();
        String sql = "SELECT location, COUNT(*) AS count, AVG(risk_score) AS avg_risk, " +
                "MAX(risk_score) AS max_risk " +
                "FROM fire_reports WHERE risk_score >= ? " +
                "GROUP BY location HAVING count >= ? " +
                "ORDER BY avg_risk DESC";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, minRiskScore);
            ps.setInt(2, minCount);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new Object[]{
                            rs.getString("location"),
                            rs.getInt("count"),
                            rs.getDouble("avg_risk"),
                            rs.getInt("max_risk")
                    });
                }
            }
        }
        return result;
    }
}
