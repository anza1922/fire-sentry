package com.firesentry;

import com.firesentry.config.AppContext;
import com.firesentry.config.DatabaseConnection;
import com.firesentry.service.DatabaseMigrator;
import com.firesentry.view.LoginFrame;
import com.firesentry.view.theme.UITheme;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;

public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        UITheme.applyGlobalTheme();

        // Load preferensi dark mode yang tersimpan
        java.io.File prefs = new java.io.File(
                System.getProperty("user.home") + java.io.File.separator +
                ".fire-sentry" + java.io.File.separator + "preferences.properties");
        if (prefs.exists()) {
            try (java.io.InputStream in = new java.io.FileInputStream(prefs)) {
                java.util.Properties p = new java.util.Properties();
                p.load(in);
                if ("true".equals(p.getProperty("dark_mode"))) {
                    UITheme.setDarkMode(true);
                }
            } catch (Exception ignored) {}
        }

        DatabaseMigrator.migrate();
        AppContext.API.start();
        AppContext.TELEGRAM_CALLBACK.start();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log.info("Menutup aplikasi...");
            AppContext.API.stop();
            AppContext.TELEGRAM_CALLBACK.stop();
            AppContext.SESSION.shutdown();
            DatabaseConnection.shutdown();
        }));

        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
