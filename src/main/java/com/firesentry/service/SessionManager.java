package com.firesentry.service;

import com.firesentry.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.concurrent.*;

public class SessionManager {

    private static final Logger log = LoggerFactory.getLogger(SessionManager.class);
    private static final SessionManager INSTANCE = new SessionManager();
    private static final long SESSION_TIMEOUT_MINUTES = 30;

    private final Map<Integer, SessionEntry> sessions = new ConcurrentHashMap<>();
    private final ScheduledExecutorService cleaner = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "session-cleaner");
        t.setDaemon(true);
        return t;
    });

    private SessionManager() {
        cleaner.scheduleAtFixedRate(this::cleanExpired, 1, 1, TimeUnit.MINUTES);
    }

    public static SessionManager getInstance() {
        return INSTANCE;
    }

    public void createSession(User user) {
        sessions.put(user.getId(), new SessionEntry(user, System.currentTimeMillis()));
        log.debug("Session created for user: {}", user.getUsername());
    }

    public void refreshSession(int userId) {
        SessionEntry entry = sessions.get(userId);
        if (entry != null) {
            entry.lastAccess = System.currentTimeMillis();
        }
    }

    public boolean isSessionValid(int userId) {
        SessionEntry entry = sessions.get(userId);
        if (entry == null) return false;
        long elapsed = System.currentTimeMillis() - entry.lastAccess;
        if (elapsed > TimeUnit.MINUTES.toMillis(SESSION_TIMEOUT_MINUTES)) {
            sessions.remove(userId);
            log.info("Session expired for user: {}", entry.user.getUsername());
            return false;
        }
        entry.lastAccess = System.currentTimeMillis();
        return true;
    }

    public void removeSession(int userId) {
        sessions.remove(userId);
    }

    public int getActiveSessionCount() {
        return sessions.size();
    }

    private void cleanExpired() {
        long now = System.currentTimeMillis();
        long timeoutMs = TimeUnit.MINUTES.toMillis(SESSION_TIMEOUT_MINUTES);
        sessions.values().removeIf(e -> (now - e.lastAccess) > timeoutMs);
    }

    public void shutdown() {
        cleaner.shutdownNow();
        sessions.clear();
    }

    private static class SessionEntry {
        final User user;
        volatile long lastAccess;

        SessionEntry(User user, long lastAccess) {
            this.user = user;
            this.lastAccess = lastAccess;
        }
    }
}
