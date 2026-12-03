package com.gridpulse.api.domain;

import java.time.Instant;
import java.util.Objects;

/** An alert raised for an asset. Mirrors the frontend Alert interface. */
public record Alert(
        String id,
        String assetId,
        AlertSeverity severity,
        String message,
        Instant raisedAt,
        boolean acknowledged) {

    public Alert {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(assetId, "assetId");
        Objects.requireNonNull(severity, "severity");
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(raisedAt, "raisedAt");
    }

    /** Returns an acknowledged copy (US-8). The original is never modified. */
    public Alert acknowledge() {
        return new Alert(id, assetId, severity, message, raisedAt, true);
    }
}