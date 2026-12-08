package com.vishal.nexus.attendance;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class AttendanceSettings {
    private final ZoneId zone;
    private final long targetSeconds;
    public AttendanceSettings(@Value("${NEXUS_ORGANIZATION_TIMEZONE}") String zone,
                              @Value("${NEXUS_DAILY_WORK_MINUTES}") int minutes) {
        this.zone = ZoneId.of(zone);
        if (minutes <= 0 || minutes > 1440) throw new IllegalArgumentException("Daily work minutes must be between 1 and 1440");
        targetSeconds = minutes * 60L;
    }
    public ZoneId zone() { return zone; }
    public long targetSeconds() { return targetSeconds; }
    public Clock clock() { return Clock.systemUTC(); }
}