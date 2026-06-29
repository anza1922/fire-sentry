package com.firesentry.service;

import com.firesentry.dao.FireReportDAO;
import com.firesentry.model.FireReport;
import com.firesentry.view.ToastNotification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Service notifikasi terpusat.
 *
 * Alur notifikasi realtime:
 *   1. Laporan baru disimpan di FireReportPanel → panggil notifyNewReport(report)
 *   2. notifyNewReport() langsung kirim Telegram + Email + toast + beep (tanpa delay)
 *   3. Polling tetap berjalan setiap 30 detik sebagai safety net untuk laporan
 *      yang masuk dari REST API atau sumber lain di luar aplikasi desktop.
 */
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    /** Interval polling sebagai safety net (bukan sumber utama notifikasi). */
    private static final int POLL_INTERVAL_SECONDS = 30;

    private final FireReportDAO reportDAO = new FireReportDAO();
    private final EmailNotificationService emailService = new EmailNotificationService();
    private final TelegramNotificationService telegramService = new TelegramNotificationService();

    /** ID laporan yang sudah pernah dinotifikasi — mencegah duplikat. */
    private final Set<Integer> notifiedIds = Collections.synchronizedSet(new HashSet<>());
    private ScheduledExecutorService scheduler;

    // ── Realtime ──────────────────────────────────────────────────────────

    /**
     * Kirim notifikasi SEGERA untuk laporan yang baru saja dibuat.
     * Dipanggil langsung dari FireReportPanel setelah laporan tersimpan.
     * Non-blocking — pengiriman Telegram/Email di background thread.
     *
     * @param report laporan yang baru disimpan
     */
    public void notifyNewReport(FireReport report) {
        if (report == null) return;

        boolean isCritical = "SANGAT TINGGI".equals(report.getRiskLevel());

        // Tandai sudah dinotifikasi supaya polling tidak kirim ulang
        notifiedIds.add(report.getId());

        if (isCritical) {
            // Kirim Telegram + Email langsung (async di background thread)
            telegramService.notifyCriticalReport(report);
            emailService.notifyCriticalReport(report);
            log.info("Notifikasi realtime dikirim untuk laporan kritis #{}", report.getId());

            // Toast di UI
            SwingUtilities.invokeLater(() -> {
                ToastNotification.show(
                        "🔥 Laporan Kritis #" + report.getId(),
                        report.getLocation() + " — Skor " + report.getRiskScore(),
                        ToastNotification.Type.DANGER
                );
                Toolkit.getDefaultToolkit().beep();
            });
        } else {
            // Laporan non-kritis: hanya toast ringan
            SwingUtilities.invokeLater(() ->
                ToastNotification.show(
                        "✓ Laporan #" + report.getId() + " tersimpan",
                        report.getLocation() + " — " + report.getRiskLevel(),
                        report.getRiskLevel().contains("TINGGI")
                                ? ToastNotification.Type.WARNING
                                : ToastNotification.Type.SUCCESS
                )
            );
        }
    }

    // ── Startup alert + polling safety net ───────────────────────────────

    /**
     * Dipanggil saat dashboard dibuka:
     * 1. Tampilkan dialog untuk laporan kritis yang sudah ada.
     * 2. Mulai polling 30 detik sebagai safety net.
     * Note: Tidak mengirim notifikasi Telegram untuk laporan yang sudah ada
     * untuk menghindari spam setiap login.
     */
    public void showCriticalAlerts(Component parent) {
        try {
            List<FireReport> critical = reportDAO.getCriticalNewReports();
            if (!critical.isEmpty()) {
                showAlertDialog(parent, critical);
                // Tandai semua laporan kritis yang sudah ada agar tidak dikirim notifikasi ulang
                critical.forEach(r -> notifiedIds.add(r.getId()));
            }
        } catch (SQLException ex) {
            log.warn("Gagal memuat notifikasi kritis saat startup", ex);
        }
        startPolling(parent);
    }

    public void startPolling(Component parent) {
        if (scheduler != null && !scheduler.isShutdown()) return;

        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "notification-poll");
            t.setDaemon(true);
            return t;
        });

        // Poll setiap 30 detik — hanya untuk menangkap laporan dari REST API
        // atau yang masuk di luar sesi desktop ini
        scheduler.scheduleAtFixedRate(() -> {
            try {
                List<FireReport> critical = reportDAO.getCriticalNewReports();
                List<FireReport> newOnes = critical.stream()
                        .filter(r -> !notifiedIds.contains(r.getId()))
                        .toList();

                if (!newOnes.isEmpty()) {
                    newOnes.forEach(r -> notifiedIds.add(r.getId()));
                    notifyMultiChannel(newOnes);

                    SwingUtilities.invokeLater(() -> {
                        String title = "⚠ " + newOnes.size() + " Laporan Kritis Baru";
                        StringBuilder msg = new StringBuilder();
                        newOnes.stream().limit(3).forEach(r ->
                                msg.append("#").append(r.getId())
                                   .append(" ").append(r.getLocation()).append("<br>"));
                        if (newOnes.size() > 3)
                            msg.append("... dan ").append(newOnes.size() - 3).append(" lainnya");
                        ToastNotification.show(title, msg.toString(), ToastNotification.Type.DANGER);
                        Toolkit.getDefaultToolkit().beep();
                    });
                }
            } catch (SQLException ex) {
                log.warn("Polling notifikasi gagal: {}", ex.getMessage());
            }
        }, POLL_INTERVAL_SECONDS, POLL_INTERVAL_SECONDS, TimeUnit.SECONDS);

        log.info("Polling notifikasi dimulai (interval: {}s)", POLL_INTERVAL_SECONDS);
    }

    private void notifyMultiChannel(List<FireReport> reports) {
        for (FireReport r : reports) {
            telegramService.notifyCriticalReport(r);
            emailService.notifyCriticalReport(r);
        }
    }

    public void stopPolling() {
        if (scheduler != null) {
            scheduler.shutdownNow();
            scheduler = null;
        }
        notifiedIds.clear();
    }

    private void showAlertDialog(Component parent, List<FireReport> reports) {
        StringBuilder message = new StringBuilder();
        message.append("⚠  Terdapat ").append(reports.size())
                .append(" laporan risiko SANGAT TINGGI dengan status BARU:\n\n");
        int limit = Math.min(5, reports.size());
        for (int i = 0; i < limit; i++) {
            FireReport r = reports.get(i);
            message.append("  #").append(r.getId())
                    .append("  ").append(r.getLocation())
                    .append("  |  Skor ").append(r.getRiskScore())
                    .append("\n");
        }
        if (reports.size() > limit)
            message.append("\n  ... dan ").append(reports.size() - limit).append(" laporan lainnya.");
        message.append("\n\nSegera tindaklanjuti laporan tersebut.");

        Toolkit.getDefaultToolkit().beep();
        JOptionPane.showMessageDialog(parent, message.toString(),
                "Peringatan Risiko Kritis", JOptionPane.WARNING_MESSAGE);
    }
}
