package com.firesentry.service;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class RiskCalculatorTest {

    @Test
    void testCalculateScoreBerat() {
        int score = RiskCalculator.calculateScore("Berat", new BigDecimal("600000000"), 3);
        assertEquals(50 + 30 + 15, score);
        assertEquals("SANGAT TINGGI", RiskCalculator.getRiskLevel(score));
    }

    @Test
    void testCalculateScoreRingan() {
        int score = RiskCalculator.calculateScore("Ringan", new BigDecimal("1000000"), 0);
        assertEquals(10 + 5 + 0, score);
        assertEquals("RENDAH", RiskCalculator.getRiskLevel(score));
    }

    @Test
    void testCalculateScoreSangatBerat() {
        int score = RiskCalculator.calculateScore("Sangat Berat", new BigDecimal("600000000"), 3);
        assertEquals(100, score);
        assertEquals("SANGAT TINGGI", RiskCalculator.getRiskLevel(score));
    }

    @Test
    void testSangatBeratCappedAt100() {
        int score = RiskCalculator.calculateScore("Sangat Berat", new BigDecimal("1000000000"), 4);
        assertEquals(100, score);
    }

    @Test
    void testMaxScoreCapped() {
        int score = RiskCalculator.calculateScore("Berat", new BigDecimal("1000000000"), 10);
        assertEquals(100, score);
    }

    @Test
    void testFrequencyCapped() {
        int score = RiskCalculator.calculateScore("Ringan", new BigDecimal("5000000"), 10);
        int score2 = RiskCalculator.calculateScore("Ringan", new BigDecimal("5000000"), 4);
        assertEquals(score, score2);
    }

    @Test
    void testGetRiskLevelBoundaries() {
        assertEquals("RENDAH", RiskCalculator.getRiskLevel(0));
        assertEquals("RENDAH", RiskCalculator.getRiskLevel(29));
        assertEquals("SEDANG", RiskCalculator.getRiskLevel(30));
        assertEquals("SEDANG", RiskCalculator.getRiskLevel(59));
        assertEquals("TINGGI", RiskCalculator.getRiskLevel(60));
        assertEquals("TINGGI", RiskCalculator.getRiskLevel(79));
        assertEquals("SANGAT TINGGI", RiskCalculator.getRiskLevel(80));
        assertEquals("SANGAT TINGGI", RiskCalculator.getRiskLevel(100));
    }
}
