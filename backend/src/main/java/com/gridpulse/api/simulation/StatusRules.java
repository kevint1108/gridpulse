package com.gridpulse.api.simulation;

import com.gridpulse.api.domain.AssetStatus;
import com.gridpulse.api.domain.Telemetry;

/**
 * Derives an asset's status from its telemetry using fixed thresholds.
 * Pure function: same reading in, same status out. Shared by the simulator (US-6)
 * and the alert engine (US-7), so both always agree on what "critical" means.
 */
public final class StatusRules {

    public static final double WARNING_LOAD_PERCENT = 85;
    public static final double CRITICAL_LOAD_PERCENT = 100;
    public static final double WARNING_TEMPERATURE_C = 90;
    public static final double CRITICAL_TEMPERATURE_C = 105;

    private StatusRules() {
        // Utility class: no instances.
    }

    public static AssetStatus statusFor(Telemetry telemetry) {
        if (telemetry.voltageKv() == 0) {
            return AssetStatus.OFFLINE; // de-energized or not reporting
        }
        if (telemetry.loadPercent() >= CRITICAL_LOAD_PERCENT
                || telemetry.temperatureC() >= CRITICAL_TEMPERATURE_C) {
            return AssetStatus.CRITICAL;
        }
        if (telemetry.loadPercent() >= WARNING_LOAD_PERCENT
                || telemetry.temperatureC() >= WARNING_TEMPERATURE_C) {
            return AssetStatus.WARNING;
        }
        return AssetStatus.NORMAL;
    }
}
