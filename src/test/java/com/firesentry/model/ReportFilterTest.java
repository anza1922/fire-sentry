package com.firesentry.model;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class ReportFilterTest {

    @Test
    void testDefaultFilter() {
        ReportFilter filter = new ReportFilter();
        assertFalse(filter.hasKeyword());
        assertFalse(filter.hasRiskFilter());
        assertFalse(filter.hasStatusFilter());
        assertFalse(filter.hasDateFrom());
        assertFalse(filter.hasDateTo());
    }

    @Test
    void testKeywordFilter() {
        ReportFilter filter = new ReportFilter();
        filter.setKeyword("kebakaran");
        assertTrue(filter.hasKeyword());
    }

    @Test
    void testRiskFilter() {
        ReportFilter filter = new ReportFilter();
        filter.setRiskLevel("TINGGI");
        assertTrue(filter.hasRiskFilter());
        filter.setRiskLevel("Semua");
        assertFalse(filter.hasRiskFilter());
    }

    @Test
    void testStatusFilter() {
        ReportFilter filter = new ReportFilter();
        filter.setStatus("BARU");
        assertTrue(filter.hasStatusFilter());
        filter.setStatus("Semua");
        assertFalse(filter.hasStatusFilter());
    }

    @Test
    void testDateFilter() {
        ReportFilter filter = new ReportFilter();
        filter.setDateFrom(LocalDate.now());
        assertTrue(filter.hasDateFrom());
        filter.setDateTo(LocalDate.now());
        assertTrue(filter.hasDateTo());
    }
}
