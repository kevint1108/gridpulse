package com.gridpulse.api.alert;

/** Thrown when an alert id is unknown or no longer active. Mapped to HTTP 404 by ApiExceptionHandler. */
public class AlertNotFoundException extends RuntimeException {

    private final String alertId;

    public AlertNotFoundException(String alertId) {
        super("No active alert with id '" + alertId + "'");
        this.alertId = alertId;
    }

    public String alertId() {
        return alertId;
    }
}
