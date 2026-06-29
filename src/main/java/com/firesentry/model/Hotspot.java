package com.firesentry.model;

import java.time.LocalDateTime;

/**
 * Model untuk hotspot - area dengan potensi risiko kebakaran tinggi.
 * Berdasarkan analisis frekuensi, skor risiko historis, dan tren.
 */
public class Hotspot {

    private String location;
    private double averageRiskScore;
    private int incidentCount;
    private int maxRiskScore;
    private LocalDateTime firstIncident;
    private LocalDateTime lastIncident;
    private double hotspotScore; // 0-100, combined metric
    private String hotspotLevel; // "LOW", "MEDIUM", "HIGH", "CRITICAL"
    private String primaryCause;
    private int daysSinceLastIncident;
    private double recurrenceRate; // incidents per month

    public Hotspot() {
    }

    public Hotspot(String location, double averageRiskScore, int incidentCount) {
        this.location = location;
        this.averageRiskScore = averageRiskScore;
        this.incidentCount = incidentCount;
        calculateHotspotMetrics();
    }

    private void calculateHotspotMetrics() {
        // Hotspot score combines frequency and severity
        // Frequency weight: 60%, Severity weight: 40%
        double frequencyScore = Math.min(100, incidentCount * 10); // 10 incidents = max frequency score
        double severityScore = averageRiskScore;
        this.hotspotScore = (frequencyScore * 0.6) + (severityScore * 0.4);

        if (hotspotScore < 30) {
            this.hotspotLevel = "LOW";
        } else if (hotspotScore < 60) {
            this.hotspotLevel = "MEDIUM";
        } else if (hotspotScore < 80) {
            this.hotspotLevel = "HIGH";
        } else {
            this.hotspotLevel = "CRITICAL";
        }

        // Calculate recurrence rate (incidents per month)
        if (firstIncident != null && lastIncident != null) {
            long monthsBetween = java.time.temporal.ChronoUnit.MONTHS.between(
                    firstIncident.toLocalDate(),
                    lastIncident.toLocalDate()
            );
            if (monthsBetween > 0) {
                this.recurrenceRate = (double) incidentCount / monthsBetween;
            } else {
                this.recurrenceRate = incidentCount;
            }
        }

        // Days since last incident
        if (lastIncident != null) {
            this.daysSinceLastIncident = (int) java.time.temporal.ChronoUnit.DAYS.between(
                    lastIncident.toLocalDate(),
                    LocalDateTime.now().toLocalDate()
            );
        }
    }

    // Getters and Setters

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public double getAverageRiskScore() {
        return averageRiskScore;
    }

    public void setAverageRiskScore(double averageRiskScore) {
        this.averageRiskScore = averageRiskScore;
    }

    public int getIncidentCount() {
        return incidentCount;
    }

    public void setIncidentCount(int incidentCount) {
        this.incidentCount = incidentCount;
    }

    public int getMaxRiskScore() {
        return maxRiskScore;
    }

    public void setMaxRiskScore(int maxRiskScore) {
        this.maxRiskScore = maxRiskScore;
    }

    public LocalDateTime getFirstIncident() {
        return firstIncident;
    }

    public void setFirstIncident(LocalDateTime firstIncident) {
        this.firstIncident = firstIncident;
    }

    public LocalDateTime getLastIncident() {
        return lastIncident;
    }

    public void setLastIncident(LocalDateTime lastIncident) {
        this.lastIncident = lastIncident;
    }

    public double getHotspotScore() {
        return hotspotScore;
    }

    public void setHotspotScore(double hotspotScore) {
        this.hotspotScore = hotspotScore;
    }

    public String getHotspotLevel() {
        return hotspotLevel;
    }

    public void setHotspotLevel(String hotspotLevel) {
        this.hotspotLevel = hotspotLevel;
    }

    public String getPrimaryCause() {
        return primaryCause;
    }

    public void setPrimaryCause(String primaryCause) {
        this.primaryCause = primaryCause;
    }

    public int getDaysSinceLastIncident() {
        return daysSinceLastIncident;
    }

    public void setDaysSinceLastIncident(int daysSinceLastIncident) {
        this.daysSinceLastIncident = daysSinceLastIncident;
    }

    public double getRecurrenceRate() {
        return recurrenceRate;
    }

    public void setRecurrenceRate(double recurrenceRate) {
        this.recurrenceRate = recurrenceRate;
    }

    @Override
    public String toString() {
        return String.format("Hotspot{location='%s', score=%.1f, level='%s', incidents=%d, avgRisk=%.1f}",
                location, hotspotScore, hotspotLevel, incidentCount, averageRiskScore);
    }
}
