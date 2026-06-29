package com.firesentry.service;

import com.firesentry.dao.FireReportDAO;
import com.firesentry.model.Hotspot;
import com.firesentry.model.RiskPrediction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Service untuk analitik prediktif risiko kebakaran.
 * <p>
 * Menggunakan statistical models untuk:
 * - Memprediksi skor risiko berdasarkan historis
 * - Mendeteksi hotspot area rawan
 * - Analisis tren musiman
 * - Early warning untuk area dengan risiko meningkat
 * </p>
 */
public class PredictiveAnalyticsService {

    private static final Logger log = LoggerFactory.getLogger(PredictiveAnalyticsService.class);

    private final FireReportDAO reportDAO;

    public PredictiveAnalyticsService() {
        this.reportDAO = new FireReportDAO();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Risk Prediction
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Prediksi risiko untuk lokasi tertentu berdasarkan data historis.
     */
    public RiskPrediction predictRisk(String location) throws SQLException {
        List<Object[]> history = reportDAO.getLocationHistory(location, 12); // 12 months history
        List<Object[]> causes = reportDAO.getCausesByLocation(location);

        if (history.isEmpty()) {
            // No historical data - return low confidence prediction
            RiskPrediction prediction = new RiskPrediction(location, 25.0, 0.2);
            prediction.setPrimaryRiskFactor("Data historis tidak tersedia");
            prediction.setTrendDirection("STABLE");
            return prediction;
        }

        // Calculate base prediction from historical average
        double historicalAvgRisk = calculateAverageRisk(history);
        double frequencyFactor = calculateFrequencyFactor(history);
        double trendFactor = calculateTrendFactor(history);

        // Combine factors (weights: historical 50%, frequency 30%, trend 20%)
        double predictedScore = (historicalAvgRisk * 0.5) + (frequencyFactor * 0.3) + (trendFactor * 0.2);
        predictedScore = Math.min(100, Math.max(0, predictedScore));

        // Calculate confidence based on data volume
        int totalIncidents = history.stream().mapToInt(row -> (Integer) row[1]).sum();
        double confidence = Math.min(0.95, 0.3 + (totalIncidents * 0.05)); // More data = higher confidence

        RiskPrediction prediction = new RiskPrediction(location, predictedScore, confidence);

        // Set trend direction
        double[] recentTrend = reportDAO.getRecentTrend();
        if (recentTrend[0] > recentTrend[1] * 1.2) {
            prediction.setTrendDirection("INCREASING");
            prediction.setTrendPercentage(((recentTrend[0] - recentTrend[1]) / recentTrend[1]) * 100);
        } else if (recentTrend[0] < recentTrend[1] * 0.8) {
            prediction.setTrendDirection("DECREASING");
            prediction.setTrendPercentage(((recentTrend[1] - recentTrend[0]) / recentTrend[1]) * 100);
        } else {
            prediction.setTrendDirection("STABLE");
        }

        // Set primary risk factor
        if (!causes.isEmpty()) {
            prediction.setPrimaryRiskFactor((String) causes.get(0)[0]);
        }

        // Predict incidents for next month based on recent trend
        double avgMonthlyIncidents = history.stream()
                .mapToInt(row -> (Integer) row[1])
                .average()
                .orElse(1.0);
        prediction.setPredictedIncidentsNextMonth((int) Math.round(avgMonthlyIncidents * (1 + (trendFactor / 100))));

        // Set contributing factors
        List<String> factors = new ArrayList<>();
        factors.add("Rata-rata risiko historis: " + String.format("%.1f", historicalAvgRisk));
        factors.add("Frekuensi kejadian: " + totalIncidents + " dalam 12 bulan");
        factors.add("Tren: " + prediction.getTrendDirection());
        if (!causes.isEmpty()) {
            factors.add("Penyebab utama: " + causes.get(0)[0]);
        }
        prediction.setContributingFactors(factors.toArray(new String[0]));

        return prediction;
    }

    /**
     * Prediksi risiko untuk semua lokasi yang memiliki data historis.
     */
    public List<RiskPrediction> predictAllRisks() throws SQLException {
        List<RiskPrediction> predictions = new ArrayList<>();
        List<Object[]> locations = reportDAO.getAllLocationFrequency();

        for (Object[] locData : locations) {
            String location = (String) locData[0];
            try {
                RiskPrediction prediction = predictRisk(location);
                predictions.add(prediction);
            } catch (SQLException e) {
                log.warn("Gagal memprediksi risiko untuk lokasi {}: {}", location, e.getMessage());
            }
        }

        // Sort by predicted risk score (descending)
        predictions.sort((a, b) -> Double.compare(b.getPredictedRiskScore(), a.getPredictedRiskScore()));

        return predictions;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Hotspot Detection
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Deteksi hotspot - area dengan risiko tinggi berdasarkan frekuensi dan severity.
     */
    public List<Hotspot> detectHotspots() throws SQLException {
        List<Hotspot> hotspots = new ArrayList<>();
        List<Object[]> locationData = reportDAO.getAllLocationFrequency();

        for (Object[] data : locationData) {
            String location = (String) data[0];
            int count = (Integer) data[1];
            double avgRisk = (Double) data[2];
            int maxRisk = (Integer) data[3];
            Timestamp first = (Timestamp) data[4];
            Timestamp last = (Timestamp) data[5];

            // Only consider locations with multiple incidents
            if (count >= 2) {
                Hotspot hotspot = new Hotspot(location, avgRisk, count);
                hotspot.setMaxRiskScore(maxRisk);
                hotspot.setFirstIncident(first != null ? first.toLocalDateTime() : null);
                hotspot.setLastIncident(last != null ? last.toLocalDateTime() : null);

                // Get primary cause for this location
                List<Object[]> causes = reportDAO.getCausesByLocation(location);
                if (!causes.isEmpty()) {
                    hotspot.setPrimaryCause((String) causes.get(0)[0]);
                }

                hotspots.add(hotspot);
            }
        }

        // Sort by hotspot score (descending)
        hotspots.sort((a, b) -> Double.compare(b.getHotspotScore(), a.getHotspotScore()));

        return hotspots;
    }

    /**
     * Get critical hotspots (HIGH or CRITICAL level).
     */
    public List<Hotspot> getCriticalHotspots() throws SQLException {
        List<Hotspot> allHotspots = detectHotspots();
        List<Hotspot> critical = new ArrayList<>();

        for (Hotspot hotspot : allHotspots) {
            if ("HIGH".equals(hotspot.getHotspotLevel()) || "CRITICAL".equals(hotspot.getHotspotLevel())) {
                critical.add(hotspot);
            }
        }

        return critical;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Seasonal Analysis
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Analisis pola musiman kebakaran.
     */
    public int[] getSeasonalPattern() throws SQLException {
        return reportDAO.getSeasonalPattern();
    }

    /**
     * Prediksi bulan dengan risiko tertinggi berdasarkan pola musiman.
     */
    public int[] getHighRiskMonths() throws SQLException {
        int[] monthlyCounts = getSeasonalPattern();
        List<Integer> highRiskMonths = new ArrayList<>();

        int avg = (int) (java.util.Arrays.stream(monthlyCounts).average().orElse(0));
        int threshold = (int) (avg * 1.5); // 50% above average

        for (int i = 0; i < 12; i++) {
            if (monthlyCounts[i] >= threshold) {
                highRiskMonths.add(i + 1); // 1-indexed month
            }
        }

        return highRiskMonths.stream().mapToInt(i -> i).toArray();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Early Warning
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Generate early warning untuk lokasi dengan tren risiko meningkat.
     */
    public List<String> generateEarlyWarnings() throws SQLException {
        List<String> warnings = new ArrayList<>();
        List<Hotspot> criticalHotspots = getCriticalHotspots();

        for (Hotspot hotspot : criticalHotspots) {
            StringBuilder warning = new StringBuilder();
            warning.append("⚠️ ").append(hotspot.getLocation()).append(" - ");

            if ("CRITICAL".equals(hotspot.getHotspotLevel())) {
                warning.append("RISIKO KRITIS");
            } else {
                warning.append("RISIKO TINGGI");
            }

            warning.append(String.format(" (Skor: %.1f, %d kejadian)",
                    hotspot.getHotspotScore(), hotspot.getIncidentCount()));

            if (hotspot.getPrimaryCause() != null) {
                warning.append(". Penyebab utama: ").append(hotspot.getPrimaryCause());
            }

            if (hotspot.getRecurrenceRate() > 1) {
                warning.append(String.format(". Tingkat kekambuhan: %.1f/bulan", hotspot.getRecurrenceRate()));
            }

            warnings.add(warning.toString());
        }

        return warnings;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Private Helper Methods
    // ─────────────────────────────────────────────────────────────────────────

    private double calculateAverageRisk(List<Object[]> history) {
        return history.stream()
                .mapToDouble(row -> (Double) row[2])
                .average()
                .orElse(30.0);
    }

    private double calculateFrequencyFactor(List<Object[]> history) {
        int totalIncidents = history.stream().mapToInt(row -> (Integer) row[1]).sum();
        // More frequent incidents = higher risk
        // Scale: 0 incidents = 0, 10+ incidents = 100
        return Math.min(100, totalIncidents * 8);
    }

    private double calculateTrendFactor(List<Object[]> history) {
        if (history.size() < 2) return 0;

        // Compare recent 3 months vs previous 3 months
        int recentSum = 0;
        int previousSum = 0;

        int splitIndex = Math.max(0, history.size() - 3);
        for (int i = 0; i < history.size(); i++) {
            int count = (Integer) history.get(i)[1];
            if (i >= splitIndex) {
                recentSum += count;
            } else {
                previousSum += count;
            }
        }

        if (previousSum == 0) return recentSum > 0 ? 20 : 0;

        double trend = ((recentSum - previousSum) / (double) previousSum) * 100;
        // Scale trend to risk factor: -50% to +50% trend maps to -20 to +20 risk factor
        return Math.max(-20, Math.min(20, trend * 0.4));
    }
}
