package com.vishal.nexus.administration;

import com.vishal.nexus.auth.AuthProperties;
import com.vishal.nexus.exceptions.NexusException;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Bounded single-instance per-admin write limiter; requires shared storage before scaling out. */
@Component
public class AdminWriteLimiter {
    private record Window(long minute, int count) {}
    private final Map<String, Window> windows = new HashMap<>();
    private final int limit;
    public AdminWriteLimiter(AuthProperties properties) { limit = properties.rateLimitPerMinute(); }
    public synchronized void check(String actor) {
        long minute = System.currentTimeMillis() / 60000;
        windows.entrySet().removeIf(e -> e.getValue().minute() != minute);
        var old = windows.get(actor);
        if ((old == null && windows.size() >= 10000) || (old != null && old.count() >= limit))
            throw new NexusException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED", "Too many administration changes. Try again next minute.");
        windows.put(actor, new Window(minute, old == null ? 1 : old.count() + 1));
    }
}