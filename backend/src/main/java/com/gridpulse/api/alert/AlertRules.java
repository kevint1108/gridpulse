package com.gridpulse.api.alert;

import static com.gridpulse.api.simulation.StatusRules.CRITICAL_LOAD_PERCENT;
import static com.gridpulse.api.simulation.StatusRules.CRITICAL_TEMPERATURE_C;
import static com.gridpulse.api.simulation.StatusRules.WARNING_LOAD_PERCENT;
import static com.gridpulse.api.simulation.StatusRules.WARNING_TEMPERATURE_C;

import com.gridpulse.api.domain.AlertSeverity;
import com.gridpulse.api.domain.Telemetry;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pure function: which thresholds does a reading cross?
 * Uses the same thresholds as StatusRules, so an asset's status and its alerts always agree.
 */
public final class AlertRules {

    private AlertRules() {
        // Utility class: no instances.
    }

    public static List<Breach> breachesFor(Telemetry telemetry) {
        if (telemetry.voltageKv() == 0) {
            // De-energized: load and temperature readings are meaningless, report only the outage.
            return List.of(new Breach(AlertCondition.OUTAGE, AlertSeverity.CRITICAL,
                    "No voltage: asset is de-energized or not reporting"));
        }

        List<Breach> breaches = new ArrayList<>(2);
        double load = telemetry.loadPercent();
        if (load >= CRITICAL_LOAD_PERCENT) {
            breaches.add(new Breach(AlertCondition.OVERLOAD, AlertSeverity.CRITICAL,
                    format("Load %.1f%% exceeds %.0f%% rated capacity", load, CRITICAL_LOAD_PERCENT)));
        } else if (load >= WARNING_LOAD_PERCENT) {
            breaches.add(new Breach(AlertCondition.OVERLOAD, AlertSeverity.WARNING,
                    format("Load %.1f%% is approaching rated capacity (warning at %.0f%%)", load, WARNING_LOAD_PERCENT)));
        }

        double temperature = telemetry.temperatureC();
        if (temperature >= CRITICAL_TEMPERATURE_C) {
            breaches.add(new Breach(AlertCondition.OVERHEAT, AlertSeverity.CRITICAL,
                    format("Temperature %.1f C exceeds %.0f C trip threshold", temperature, CRITICAL_TEMPERATURE_C)));
        } else if (temperature >= WARNING_TEMPERATURE_C) {
            breaches.add(new Breach(AlertCondition.OVERHEAT, AlertSeverity.WARNING,
                    format("Temperature %.1f C is above %.0f C warning threshold", temperature, WARNING_TEMPERATURE_C)));
        }
        return List.copyOf(breaches);
    }

    /** Locale.ROOT: always "91.5", never "91,5", whatever the server's language. */
    private static String format(String template, Object... args) {
        return String.format(Locale.ROOT, template, args);
    }
}
