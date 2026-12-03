package com.gridpulse.api.domain;

import java.time.Instant;
import java.util.Objects;

/** Latest sensor reading. Units are part of the field names, exactly like the frontend. */
public record Telemetry(double voltageKv, double loadPercent, double temperatureC, Instant recordedAt) {

    public Telemetry {
        Objects.requireNonNull(recordedAt, "recordedAt");
        if (voltageKv < 0) {
            throw new IllegalArgumentException("voltageKv must be >= 0: " + voltageKv);
        }
        if (loadPercent < 0) {
            throw new IllegalArgumentException("loadPercent must be >= 0: " + loadPercent);
        }
    }
}