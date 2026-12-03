package com.gridpulse.api.domain;

/**
 * Severity of an alert. Only abnormal states raise alerts,
 * so this is a subset of AssetStatus (same as the frontend).
 */
public enum AlertSeverity {
    WARNING,
    CRITICAL
}