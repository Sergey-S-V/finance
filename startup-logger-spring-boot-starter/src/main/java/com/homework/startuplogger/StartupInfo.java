package com.homework.startuplogger;

import java.time.Instant;

public record StartupInfo(String profiles, String version, String database, Instant startedAt, long durationMs) {
}
