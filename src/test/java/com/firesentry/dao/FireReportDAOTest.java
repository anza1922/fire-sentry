package com.firesentry.dao;

import com.firesentry.model.FireReport;
import com.firesentry.model.ReportFilter;
import com.firesentry.model.ReportStatus;
import org.junit.jupiter.api.*;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tes integrasi FireReportDAO menggunakan H2 in-memory database.
 *
 * FireReportDAOH2 adalah subclass yang meng-override getConnection()
 * untuk menggunakan H2 alih-alih MySQL produksi — tidak ada dependency
 * ke server database eksternal.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class FireReportDAOTest {

    /** Subclass DAO yang redirect koneksi ke H2 in-memory. */
    static class FireReportDAOH2 extends FireReportDAO {
        @Override
        protected java.sql.Connection getConn() throws SQLException {
            return TestDatabaseSetup.getConnection();
        }
    }

    private FireReportDAOH2 dao;

    @BeforeAll
    static void initDb() throws SQLException {
        // Schema sudah dibuat oleh static initializer TestDatabaseSetup
        TestDatabaseSetup.clearReports();
    }

    @BeforeEach
    void setUp() throws SQLException {
        dao = new FireReportDAOH2();
        TestDatabaseSetup.clearReports();
    }

    // ── Helper ────────────────────────────────────────────────────────────
    private FireReport sampleReport(String location, String severity, double loss) {
        FireReport r = new FireReport();
        r.setLocation(location);
        r.setReportDate(LocalDateTime.now());
        r.setReporterId(1); // admin default
        r.setFireCause("Korsleting Listrik");
        r.setSeverityLevel(severity);
        r.setEstimatedLoss(BigDecimal.valueOf(loss));
        r.setDescription("Test laporan");
        r.setRiskScore(75);
        r.setRiskLevel("TINGGI");
        r.setStatus(ReportStatus.BARU);
        return r;
    }

    // ── addReport ─────────────────────────────────────────────────────────

    @Test @Order(1)
    void addReport_returnsPositiveId() throws SQLException {
        FireReport r = sampleReport("Jl. Sudirman", "Berat", 50_000_000);
        int id = dao.addReport(r);
        assertTrue(id > 0, "ID harus > 0 setelah insert");
    }

    @Test @Order(2)
    void addReport_dataPersisted() throws SQLException {
        FireReport r = sampleReport("Jl. Thamrin", "Sedang", 10_000_000);
        r.setLatitude(-6.195);
        r.setLongitude(106.823);
        int id = dao.addReport(r);

        FireReport loaded = dao.getReportById(id);
        assertNotNull(loaded);
        assertEquals("Jl. Thamrin", loaded.getLocation());
        assertEquals("Sedang", loaded.getSeverityLevel());
        assertEquals(0, BigDecimal.valueOf(10_000_000).compareTo(loaded.getEstimatedLoss()));
        assertEquals(-6.195, loaded.getLatitude(), 0.0001);
        assertEquals(106.823, loaded.getLongitude(), 0.0001);
        assertEquals(ReportStatus.BARU, loaded.getStatus());
    }

    // ── getAllReports / searchReportsPaged ────────────────────────────────

    @Test @Order(3)
    void getAllReports_returnsAllInserted() throws SQLException {
        dao.addReport(sampleReport("Lokasi A", "Ringan", 1_000_000));
        dao.addReport(sampleReport("Lokasi B", "Berat",  100_000_000));
        dao.addReport(sampleReport("Lokasi C", "Sedang", 30_000_000));

        List<FireReport> all = dao.getAllReports();
        assertEquals(3, all.size());
    }

    @Test @Order(4)
    void searchReportsPaged_pageSizeRespected() throws SQLException {
        for (int i = 0; i < 5; i++)
            dao.addReport(sampleReport("Lokasi " + i, "Ringan", i * 1_000_000L));

        List<FireReport> page1 = dao.searchReportsPaged(new ReportFilter(), 3, 0);
        List<FireReport> page2 = dao.searchReportsPaged(new ReportFilter(), 3, 3);

        assertEquals(3, page1.size());
        assertEquals(2, page2.size());
    }

    @Test @Order(5)
    void searchReportsPaged_keywordFilter() throws SQLException {
        dao.addReport(sampleReport("Menteng Jakarta", "Berat", 50_000_000));
        dao.addReport(sampleReport("Bandung Kota", "Ringan", 5_000_000));

        ReportFilter f = new ReportFilter();
        f.setKeyword("Jakarta");
        List<FireReport> result = dao.searchReportsPaged(f, 10, 0);

        assertEquals(1, result.size());
        assertTrue(result.get(0).getLocation().contains("Jakarta"));
    }

    // ── updateReport ──────────────────────────────────────────────────────

    @Test @Order(6)
    void updateReport_changesAreSaved() throws SQLException {
        int id = dao.addReport(sampleReport("Lama", "Ringan", 1_000_000));

        FireReport update = dao.getReportById(id);
        update.setLocation("Baru");
        update.setSeverityLevel("Berat");
        update.setEstimatedLoss(BigDecimal.valueOf(200_000_000));
        update.setRiskScore(90);
        update.setRiskLevel("SANGAT TINGGI");
        dao.updateReport(update);

        FireReport loaded = dao.getReportById(id);
        assertEquals("Baru", loaded.getLocation());
        assertEquals("Berat", loaded.getSeverityLevel());
        assertEquals("SANGAT TINGGI", loaded.getRiskLevel());
    }

    // ── updateStatus ──────────────────────────────────────────────────────

    @Test @Order(7)
    void updateStatus_changesStatusCorrectly() throws SQLException {
        int id = dao.addReport(sampleReport("Test Status", "Sedang", 5_000_000));

        dao.updateStatus(id, ReportStatus.DIPROSES);
        assertEquals(ReportStatus.DIPROSES, dao.getReportById(id).getStatus());

        dao.updateStatus(id, ReportStatus.SELESAI);
        assertEquals(ReportStatus.SELESAI, dao.getReportById(id).getStatus());
    }

    // ── deleteReport ──────────────────────────────────────────────────────

    @Test @Order(8)
    void deleteReport_reportNoLongerExists() throws SQLException {
        int id = dao.addReport(sampleReport("Akan Dihapus", "Ringan", 500_000));
        assertNotNull(dao.getReportById(id));

        dao.deleteReport(id);
        assertNull(dao.getReportById(id));
    }

    // ── countReports ──────────────────────────────────────────────────────

    @Test @Order(9)
    void countReports_matchesInsertCount() throws SQLException {
        dao.addReport(sampleReport("A", "Ringan", 1_000_000));
        dao.addReport(sampleReport("B", "Berat",  100_000_000));

        assertEquals(2, dao.countReports(new ReportFilter()));
    }

    @Test @Order(10)
    void countReports_withStatusFilter() throws SQLException {
        int id1 = dao.addReport(sampleReport("P", "Ringan", 1_000_000));
        int id2 = dao.addReport(sampleReport("Q", "Berat",  100_000_000));
        dao.updateStatus(id2, ReportStatus.DIPROSES);

        ReportFilter f = new ReportFilter();
        f.setStatus(ReportStatus.BARU);
        assertEquals(1, dao.countReports(f));

        f.setStatus(ReportStatus.DIPROSES);
        assertEquals(1, dao.countReports(f));
    }

    // ── countByRiskLevel ──────────────────────────────────────────────────

    @Test @Order(11)
    void countByRiskLevel_distributionCorrect() throws SQLException {
        FireReport r1 = sampleReport("X", "Ringan", 1_000_000);
        r1.setRiskLevel("RENDAH"); r1.setRiskScore(15);
        dao.addReport(r1);

        FireReport r2 = sampleReport("Y", "Berat", 100_000_000);
        r2.setRiskLevel("SANGAT TINGGI"); r2.setRiskScore(90);
        dao.addReport(r2);

        int[] counts = dao.countByRiskLevel();
        assertEquals(1, counts[0]); // RENDAH
        assertEquals(0, counts[1]); // SEDANG
        assertEquals(0, counts[2]); // TINGGI
        assertEquals(1, counts[3]); // SANGAT TINGGI
    }

    // ── getReportsWithCoordinates ─────────────────────────────────────────

    @Test @Order(12)
    void getReportsWithCoordinates_onlyGpsReports() throws SQLException {
        FireReport withGps = sampleReport("GPS Ada", "Sedang", 10_000_000);
        withGps.setLatitude(-6.2);
        withGps.setLongitude(106.8);
        dao.addReport(withGps);

        FireReport noGps = sampleReport("GPS Tidak Ada", "Ringan", 1_000_000);
        dao.addReport(noGps);

        List<FireReport> gpsReports = dao.getReportsWithCoordinates();
        assertEquals(1, gpsReports.size());
        assertEquals("GPS Ada", gpsReports.get(0).getLocation());
    }

    // ── getCriticalNewReports ─────────────────────────────────────────────

    @Test @Order(13)
    void getCriticalNewReports_onlySangatTinggiAndBaru() throws SQLException {
        FireReport critical = sampleReport("Kritis", "Sangat Berat", 600_000_000);
        critical.setRiskLevel("SANGAT TINGGI");
        critical.setRiskScore(95);
        dao.addReport(critical);

        FireReport normal = sampleReport("Normal", "Ringan", 1_000_000);
        normal.setRiskLevel("RENDAH");
        normal.setRiskScore(15);
        dao.addReport(normal);

        List<FireReport> result = dao.getCriticalNewReports();
        assertEquals(1, result.size());
        assertEquals("SANGAT TINGGI", result.get(0).getRiskLevel());
        assertEquals(ReportStatus.BARU, result.get(0).getStatus());
    }

    @Test @Order(14)
    void getCriticalNewReports_excludesProcessed() throws SQLException {
        FireReport r = sampleReport("Kritis Diproses", "Sangat Berat", 600_000_000);
        r.setRiskLevel("SANGAT TINGGI");
        r.setRiskScore(95);
        int id = dao.addReport(r);
        dao.updateStatus(id, ReportStatus.DIPROSES);

        List<FireReport> result = dao.getCriticalNewReports();
        assertTrue(result.isEmpty(), "Laporan DIPROSES tidak boleh muncul sebagai kritis baru");
    }

    // ── getTotalReports / getReportsThisMonth ─────────────────────────────

    @Test @Order(15)
    void getTotalReports_countAllRecords() throws SQLException {
        dao.addReport(sampleReport("T1", "Ringan", 1_000_000));
        dao.addReport(sampleReport("T2", "Sedang", 5_000_000));
        dao.addReport(sampleReport("T3", "Berat",  50_000_000));

        assertEquals(3, dao.getTotalReports());
    }

    @Test @Order(16)
    void getAverageRiskScore_correct() throws SQLException {
        FireReport r1 = sampleReport("A", "Ringan", 1_000_000);
        r1.setRiskScore(20); dao.addReport(r1);
        FireReport r2 = sampleReport("B", "Berat", 100_000_000);
        r2.setRiskScore(80); dao.addReport(r2);

        double avg = dao.getAverageRiskScore();
        assertEquals(50.0, avg, 0.1);
    }
}
