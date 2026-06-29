package com.firesentry.service;

import com.firesentry.model.FireReport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.mail.*;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;
import java.util.Properties;

public class EmailNotificationService {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationService.class);
    private final String host;
    private final int port;
    private final String username;
    private final String password;
    private final String fromAddress;
    private final String[] recipients;
    private final boolean enabled;

    public EmailNotificationService() {
        this.host = getEnv("SMTP_HOST", "smtp.gmail.com");
        this.port = Integer.parseInt(getEnv("SMTP_PORT", "587"));
        this.username = getEnv("SMTP_USERNAME", "");
        this.password = getEnv("SMTP_PASSWORD", "");
        this.fromAddress = getEnv("SMTP_FROM", username);
        String recip = getEnv("NOTIFICATION_EMAILS", "");
        this.recipients = recip.isEmpty() ? new String[0] : recip.split(",");
        this.enabled = !username.isEmpty() && recipients.length > 0;
        if (enabled) {
            log.info("Email notification aktif ({} penerima)", recipients.length);
        }
    }

    public void notifyCriticalReport(FireReport report) {
        if (!enabled) return;
        String subject = String.format("[FIRE SENTRY] Laporan Kritis #%d - %s", report.getId(), report.getLocation());
        String body = String.format("""
                LAPORAN KEBAKARAN RISIKO SANGAT TINGGI
                
                ID Laporan : %d
                Lokasi     : %s
                Penyebab   : %s
                Keparahan  : %s
                Kerugian   : Rp %,.0f
                Skor Risiko: %d (%s)
                
                Segera tindak lanjuti laporan ini.
                """, report.getId(), report.getLocation(), report.getFireCause(),
                report.getSeverityLevel(), report.getEstimatedLoss(),
                report.getRiskScore(), report.getRiskLevel());
        send(subject, body);
    }

    public void send(String subject, String body) {
        if (!enabled) return;
        Properties props = new Properties();
        props.put("mail.smtp.host", host);
        props.put("mail.smtp.port", port);
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");

        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username, password);
            }
        });

        for (String recipient : recipients) {
            try {
                Message msg = new MimeMessage(session);
                msg.setFrom(new InternetAddress(fromAddress));
                msg.setRecipient(Message.RecipientType.TO, new InternetAddress(recipient.trim()));
                msg.setSubject(subject);
                msg.setText(body);
                Transport.send(msg);
                log.info("Email notifikasi terkirim ke {}", recipient);
            } catch (MessagingException e) {
                log.error("Gagal kirim email ke {}: {}", recipient, e.getMessage());
            }
        }
    }

    private String getEnv(String key, String def) {
        // Prioritas: env var → system property (diset oleh SettingsPanel) → default
        String val = System.getenv(key);
        if (val != null && !val.isEmpty()) return val;
        val = System.getProperty(key);
        return (val != null && !val.isEmpty()) ? val : def;
    }
}
