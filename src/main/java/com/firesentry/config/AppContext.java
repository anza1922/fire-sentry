package com.firesentry.config;

import com.firesentry.controller.RestApiServer;
import com.firesentry.model.Permission;
import com.firesentry.model.User;
import com.firesentry.service.AiAssistantService;
import com.firesentry.service.AuditService;
import com.firesentry.service.NotificationService;
import com.firesentry.service.SessionManager;
import com.firesentry.service.TelegramCallbackService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.util.Properties;

public final class AppContext {

    private static final Logger log = LoggerFactory.getLogger(AppContext.class);
    /** Path konfigurasi AI — disimpan di home dir agar berfungsi di JAR maupun dev. */
    private static final String AI_PROPS_PATH = System.getProperty("user.home")
            + java.io.File.separator + ".fire-sentry"
            + java.io.File.separator + "ai.properties";

    public static final AuditService AUDIT = new AuditService();
    public static final RestApiServer API = RestApiServer.getInstance(8080);
    public static final SessionManager SESSION = SessionManager.getInstance();
    public static final TelegramCallbackService TELEGRAM_CALLBACK = new TelegramCallbackService();

    /** Lazy-init NotificationService — dibuat saat pertama dipanggil, setelah UI ready. */
    private static volatile NotificationService notificationService;

    public static NotificationService getNotification() {
        if (notificationService == null) {
            synchronized (AppContext.class) {
                if (notificationService == null) {
                    notificationService = new NotificationService();
                }
            }
        }
        return notificationService;
    }

    /** Singleton AiAssistantService — lazy init saat API key berubah. */
    private static volatile AiAssistantService aiAssistant;

    private static volatile User currentUser;

    private AppContext() {
    }

    // ── AI Assistant ──────────────────────────────────────────────────────

    /**
     * Kembalikan instance AiAssistantService yang sudah dikonfigurasi.
     * Membuat instance baru bila belum ada.
     */
    public static synchronized AiAssistantService getAiAssistant() {
        if (aiAssistant == null) {
            aiAssistant = new AiAssistantService(loadApiKey());
        }
        return aiAssistant;
    }

    /**
     * Simpan API key baru dan re-create service instance.
     *
     * @param apiKey key baru dari user
     */
    public static synchronized void setAiApiKey(String apiKey) {
        saveApiKey(apiKey);
        aiAssistant = new AiAssistantService(apiKey);
        log.info("AI API key diperbarui.");
    }

    /** Baca API key yang tersimpan. */
    public static String loadApiKey() {
        File f = new File(AI_PROPS_PATH);
        if (!f.exists()) return "";
        Properties p = new Properties();
        try (InputStream in = new FileInputStream(f)) {
            p.load(in);
            return p.getProperty("groq.api.key", p.getProperty("gemini.api.key", ""));
        } catch (IOException e) {
            log.warn("Tidak dapat membaca ai.properties: {}", e.getMessage());
            return "";
        }
    }

    private static void saveApiKey(String apiKey) {
        Properties p = new Properties();
        p.setProperty("groq.api.key", apiKey != null ? apiKey.trim() : "");
        File f = new File(AI_PROPS_PATH);
        try {
            f.getParentFile().mkdirs();
            try (OutputStream out = new FileOutputStream(f)) {
                p.store(out, "Fire Sentry — AI Assistant Configuration");
            }
        } catch (IOException e) {
            log.error("Tidak dapat menyimpan ai.properties: {}", e.getMessage());
        }
    }

    // ── Session ───────────────────────────────────────────────────────────

    public static void setCurrentUser(User user) {
        currentUser = user;
        if (user != null) {
            SESSION.createSession(user);
        }
    }

    public static User getCurrentUser() {
        if (currentUser != null) {
            if (!SESSION.isSessionValid(currentUser.getId())) {
                currentUser = null;
            }
        }
        return currentUser;
    }

    public static void clearSession() {
        if (currentUser != null) {
            SESSION.removeSession(currentUser.getId());
        }
        currentUser = null;
    }

    public static boolean hasPermission(Permission permission) {
        return currentUser != null && currentUser.can(permission);
    }
}
