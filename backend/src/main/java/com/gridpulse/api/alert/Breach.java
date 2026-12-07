package com.gridpulse.api.alert;

import com.gridpulse.api.domain.AlertSeverity;
import java.util.Objects;

/** One threshold that a telemetry reading crosses right now, with a human-readable cause. */
public record Breach(AlertCondition condition, AlertSeverity severity, String message) {

    public Breach {
        Objects.requireNonNull(condition, "condition");
        Objects.requireNonNull(severity, "severity");
        Objects.requireNonNull(message, "message");
    }
}
