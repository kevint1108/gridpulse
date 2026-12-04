package com.gridpulse.api.simulation;

import static org.assertj.core.api.Assertions.assertThat;

import com.gridpulse.api.domain.AssetStatus;
import com.gridpulse.api.domain.Telemetry;
import java.time.Instant;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StatusRulesTest {

    private static final Instant NOW = Instant.parse("2026-12-01T09:00:00Z");

    @ParameterizedTest(name = "{0} kV, {1}% load, {2} C -> {3}")
    @CsvSource({
            // healthy
            "12.47, 50,   40,    NORMAL",
            // just below every threshold
            "12.47, 84.9, 89.9,  NORMAL",
            // warning boundaries (each condition on its own)
            "12.47, 85,   40,    WARNING",
            "12.47, 50,   90,    WARNING",
            // critical boundaries (each condition on its own)
            "12.47, 100,  40,    CRITICAL",
            "12.47, 50,   105,   CRITICAL",
            // the Loma Linda transformer from the seed data
            "11.9,  108,  112,   CRITICAL",
            // de-energized
            "0,     0,    21,    OFFLINE",
            // offline wins over everything else
            "0,     120,  120,   OFFLINE"
    })
    void derivesStatusFromThresholds(
            double voltageKv, double loadPercent, double temperatureC, AssetStatus expected) {
        var telemetry = new Telemetry(voltageKv, loadPercent, temperatureC, NOW);

        assertThat(StatusRules.statusFor(telemetry)).isEqualTo(expected);
    }
}
