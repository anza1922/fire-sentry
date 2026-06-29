package com.firesentry.model;

import java.time.LocalDateTime;

/**
 * Model untuk hasil prediksi risiko kebakaran.
 * Berisi prediksi skor risiko, tingkat keyakinan, dan faktor-faktor yang mempengaruhi.
 */
public class RiskPrediction {

    private String location;
    private double predictedRiskScore;
    private String predictedRiskLevel;
    private double confidence;
    private LocalDateTime predictionDate;
    private String primaryRiskFactor;
    private String[] contributingFactors;
    private int predictedIncidentsNextMonth;
    private String trendDirection; // "INCREASING", "DECREASING", "STABLE"
    private double trendPercentage;

    public RiskPrediction() {
        this.predictionDate = LocalDateTime.now();
    }

    public RiskPrediction(String location, double predictedRiskScore, double confidence) {
        this.location = location;
        this.predictedRiskScore = predictedRiskScore;
        this.confidence = confidence;
        this.predictionDate = LocalDateTime.now();
        this.predictedRiskLevel = calculateRiskLevel(predictedRiskScore);
    }

    private String calculateRiskLevel(double score) {
        if (score < 30) return "RENDAH";
        if (score < 60) return "SEDANG";
        if (score < 80) return "TINGGI";
        return "SANGAT TINGGI";
    }

    // Getters and Setters

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public double getPredictedRiskScore() {
        return predictedRiskScore;
    }

    public void setPredictedRiskScore(double predictedRiskScore) {
        this.predictedRiskScore = predictedRiskScore;
        this.predictedRiskLevel = calculateRiskLevel(predictedRiskScore);
    }

    public String getPredictedRiskLevel() {
        return predictedRiskLevel;
    }

    public void setPredictedRiskLevel(String predictedRiskLevel) {
        this.predictedRiskLevel = predictedRiskLevel;
    }

    public double getConfidence() {
        return confidence;
    }

    public void setConfidence(double confidence) {
        this.confidence = confidence;
    }

    public LocalDateTime getPredictionDate() {
        return predictionDate;
    }

    public void setPredictionDate(LocalDateTime predictionDate) {
        this.predictionDate = predictionDate;
    }

    public String getPrimaryRiskFactor() {
        return primaryRiskFactor;
    }

    public void setPrimaryRiskFactor(String primaryRiskFactor) {
        this.primaryRiskFactor = primaryRiskFactor;
    }

    public String[] getContributingFactors() {
        return contributingFactors;
    }

    public void setContributingFactors(String[] contributingFactors) {
        this.contributingFactors = contributingFactors;
    }

    public int getPredictedIncidentsNextMonth() {
        return predictedIncidentsNextMonth;
    }

    public void setPredictedIncidentsNextMonth(int predictedIncidentsNextMonth) {
        this.predictedIncidentsNextMonth = predictedIncidentsNextMonth;
    }

    public String getTrendDirection() {
        return trendDirection;
    }

    public void setTrendDirection(String trendDirection) {
        this.trendDirection = trendDirection;
    }

    public double getTrendPercentage() {
        return trendPercentage;
    }

    public void setTrendPercentage(double trendPercentage) {
        this.trendPercentage = trendPercentage;
    }

    @Override
    public String toString() {
        return String.format("RiskPrediction{location='%s', score=%.1f, level='%s', confidence=%.1f%%, trend=%s}",
                location, predictedRiskScore, predictedRiskLevel, confidence * 100, trendDirection);
    }
}
