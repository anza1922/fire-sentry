package com.firesentry.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class LoginRateLimiter {

    private static final Logger log = LoggerFactory.getLogger(LoginRateLimiter.class);
    private static final LoginRateLimiter INSTANCE = new LoginRateLimiter();
    private static final int MAX_ATTEMPTS = 5;
    private static final long BLOCK_DURATION_MINUTES = 15;

    private final Map<String, AttemptEntry> attempts = new ConcurrentHashMap<>();
    private final ScheduledExecutorService cleaner = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "rate-limiter-cleaner");
        t.setDaemon(true);
        return t;
    });

    private LoginRateLimiter() {
        cleaner.scheduleAtFixedRate(this::cleanExpired, 1, 1, TimeUnit.MINUTES);
    }

    public static LoginRateLimiter getInstance() {
        return INSTANCE;
    }

    public boolean isBlocked(String username) {
        AttemptEntry entry = attempts.get(username.toLowerCase());
        if (entry == null) return false;
        if (entry.count >= MAX_ATTEMPTS) {
            long elapsed = System.currentTimeMillis() - entry.blockStart;
            if (elapsed < TimeUnit.MINUTES.toMillis(BLOCK_DURATION_MINUTES)) {
                return true;
            }
            attempts.remove(username.toLowerCase());
            return false;
        }
        return false;
    }

    public long getBlockRemainingSeconds(String username) {
        AttemptEntry entry = attempts.get(username.toLowerCase());
        if (entry == null || entry.count < MAX_ATTEMPTS) return 0;
        long elapsed = System.currentTimeMillis() - entry.blockStart;
        long remaining = TimeUnit.MINUTES.toMillis(BLOCK_DURATION_MINUTES) - elapsed;
        return Math.max(0, TimeUnit.MILLISECONDS.toSeconds(remaining));
    }

    public void recordFailed(String username) {
        attempts.compute(username.toLowerCase(), (key, entry) -> {
            if (entry == null) {
                return new AttemptEntry(1, System.currentTimeMillis());
            }
            entry.count++;
            if (entry.count >= MAX_ATTEMPTS) {
                entry.blockStart = System.currentTimeMillis();
                log.warn("Akun {} diblokir sementara karena {}x percobaan gagal", username, MAX_ATTEMPTS);
            }
            return entry;
        });
    }

    public void reset(String username) {
        attempts.remove(username.toLowerCase());
    }

    private void cleanExpired() {
        long now = System.currentTimeMillis();
        long blockMs = TimeUnit.MINUTES.toMillis(BLOCK_DURATION_MINUTES);
        attempts.values().removeIf(e ->
            (e.count >= MAX_ATTEMPTS && (now - e.blockStart) > blockMs) ||
            (e.count < MAX_ATTEMPTS && (now - e.blockStart) > TimeUnit.MINUTES.toMillis(60))
        );
    }

    public void shutdown() {
        cleaner.shutdownNow();
        attempts.clear();
    }

    private static class AttemptEntry {
        int count;
        long blockStart;

        AttemptEntry(int count, long blockStart) {
            this.count = count;
            this.blockStart = blockStart;
        }
    }
}
