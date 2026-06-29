package com.firesentry.service;

import com.firesentry.dao.FireReportDAO;
import com.firesentry.model.FireReport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class ReportSchedulerService {

    private static final Logger log = LoggerFactory.getLogger(ReportSchedulerService.class);
    private static final ReportSchedulerService INSTANCE = new ReportSchedulerService();

    private final FireReportDAO reportDAO = new FireReportDAO();
    private final ExportService exportService = new ExportService();
    private ScheduledExecutorService scheduler;
    private String mode = "TIDAK AKTIF";

    private ReportSchedulerService() {}

    public static ReportSchedulerService getInstance() {
        return INSTANCE;
    }

    public void startDaily() {
        stop();
        mode = "Harian";
        schedule(24, TimeUnit.HOURS);
        log.info("Scheduler laporan harian diaktifkan.");
    }

    public void startWeekly() {
        stop();
        mode = "Mingguan";
        schedule(7 * 24, TimeUnit.HOURS);
        log.info("Scheduler laporan mingguan diaktifkan.");
    }

    public void stop() {
        if (scheduler != null) {
            scheduler.shutdownNow();
            scheduler = null;
        }
        mode = "TIDAK AKTIF";
    }

    public boolean isRunning() {
        return scheduler != null && !scheduler.isShutdown();
    }

    public String getMode() {
        return mode;
    }

    private void schedule(long intervalHours, TimeUnit unit) {
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "report-scheduler");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleAtFixedRate(this::runExport, 0, intervalHours, unit);
    }

    private void runExport() {
        try {
            List<FireReport> reports = reportDAO.getAllReports();
            Path exportDir = Path.of("exports", "scheduled");
            exportService.exportCsv(reports, exportDir);
            exportService.exportPdf(reports, exportDir);
            log.info("Scheduled export berhasil: {} laporan ke {}", reports.size(), exportDir);
        } catch (Exception ex) {
            log.warn("Scheduled export gagal: {}", ex.getMessage(), ex);
        }
    }
}
