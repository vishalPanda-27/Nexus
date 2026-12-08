package com.vishal.nexus.administration;

import com.vishal.nexus.auth.AuthProperties;
import com.vishal.nexus.exceptions.NexusException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AdminWriteLimiterTest {
    @Test void twentyWritesAllowedAndTwentyFirstRejected() {
        var limiter = new AdminWriteLimiter(new AuthProperties("http://localhost:8080", "noreply@example.test", false, "Lax", 60, 12, 30, 20));
        for (int n = 0; n < 20; n++) assertDoesNotThrow(() -> limiter.check("admin"));
        assertEquals(429, assertThrows(NexusException.class, () -> limiter.check("admin")).getStatus().value());
        assertDoesNotThrow(() -> limiter.check("another-admin"));
    }
}