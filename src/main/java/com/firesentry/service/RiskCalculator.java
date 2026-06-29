package com.firesentry.service;

import java.math.BigDecimal;

/**
 * Logika analisis risiko kebakaran.
 *
 * Skor dihitung dari 3 faktor:
 *  1. Tingkat keparahan kejadian (Ringan/Sedang/Berat)
 *  2. Estimasi kerugian (Rp)
 *  3. Frekuensi kejadian di lokasi yang sama (riwayat)
 *
 * Skor akhir berskala 0-100, kemudian dipetakan ke kategori risiko.
 */
public class RiskCalculator {

    private RiskCalculator() {
    }

    public static int calculateScore(String severityLevel, BigDecimal estimatedLoss, int frequencyAtLocation) {
        int score = 0;

        // Faktor 1: tingkat keparahan (bobot terbesar, maks 65)
        if (severityLevel != null) {
            switch (severityLevel.trim().toLowerCase()) {
                case "sangat berat":
                    score += 65;
                    break;
                case "berat":
                    score += 50;
                    break;
                case "sedang":
                    score += 30;
                    break;
                case "ringan":
                    score += 10;
                    break;
                default:
                    score += 10;
            }
        }

        // Faktor 2: estimasi kerugian (maks 30)
        double loss = estimatedLoss != null ? estimatedLoss.doubleValue() : 0;
        if (loss > 500_000_000) {
            score += 30;
        } else if (loss > 100_000_000) {
            score += 20;
        } else if (loss > 10_000_000) {
            score += 10;
        } else {
            score += 5;
        }

        // Faktor 3: frekuensi kejadian di lokasi tersebut (maks 20)
        score += Math.min(frequencyAtLocation * 5, 20);

        return Math.min(score, 100);
    }

    public static String getRiskLevel(int score) {
        if (score >= 80) {
            return "SANGAT TINGGI";
        } else if (score >= 60) {
            return "TINGGI";
        } else if (score >= 30) {
            return "SEDANG";
        } else {
            return "RENDAH";
        }
    }
}
