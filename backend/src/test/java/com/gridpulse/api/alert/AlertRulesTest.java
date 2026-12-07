package com.gridpulse.api.alert;

import static org.assertj.core.api.Assertions.assertThat;

import com.gridpulse.api.domain.AlertSeverity;
import com.gridpulse.api.domain.Telemetry;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AlertRulesTest {

    private static final Instant NOW = Instant.parse("2026-12-06T12:00:00Z");

    private static List<Breach> breaches(double voltageKv, double loadPercent, double temperatureC) {
        return AlertRules.breachesFor(new Telemetry(voltageKv, loadPercent, temperatureC, NOW));
    }

    @Test
    void healthyReadingHasNoBreaches() {
        assertThat(breaches(115, 60, 57)).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
        // load,  severity
        "84.9,  ",
        "85,    WARNING",
        "99.9,  WARNING",
        "100,   CRITICAL",
        "130,   CRITICAL",
    })
    void loadThresholdsMatchStatusRules(double loadPercent, AlertSeverity expected) {
        List<Breach> overloads = breaches(12.47, loadPercent, 50).stream()
                .filter(breach -> breach.condition() == AlertCondition.OVERLOAD)
                .toList();

        if (expected == null) {
            assertThat(overloads).isEmpty();
        } else {
            assertThat(overloads).singleElement().extracting(Breach::severity).isEqualTo(expected);
        }
    }

    @ParameterizedTest
    @CsvSource({
        // temperature, severity
        "89.9,  ",
        "90,    WARNING",
        "104.9, WARNING",
        "105,   CRITICAL",
    })
    void temperatureThresholdsMatchStatusRules(double temperatureC, AlertSeverity expected) {
        List<Breach> overheats = breaches(12.47, 50, temperatureC).stream()
                .filter(breach -> breach.condition() == AlertCondition.OVERHEAT)
                .toList();

        if (expected == null) {
            assertThat(overheats).isEmpty();
        } else {
            assertThat(overheats).singleElement().extracting(Breach::severity).isEqualTo(expected);
        }
    }

    @Test
    void overloadedAndOverheatedAssetHasTwoBreachesWithExplainingMessages() {
        List<Breach> lomaLinda = breaches(11.9, 108, 112);

        assertThat(lomaLinda).extracting(Breach::condition)
                .containsExactly(AlertCondition.OVERLOAD, AlertCondition.OVERHEAT);
        assertThat(lomaLinda).extracting(Breach::message)
                .containsExactly("Load 108.0% exceeds 100% rated capacity",
                        "Temperature 112.0 C exceeds 105 C trip threshold");
    }

    @Test
    void deEnergizedAssetReportsOnlyTheOutage() {
        List<Breach> offline = breaches(0, 0, 120); // still hot, but the temperature is not the problem

        assertThat(offline).singleElement().satisfies(breach -> {
            assertThat(breach.condition()).isEqualTo(AlertCondition.OUTAGE);
            assertThat(breach.severity()).isEqualTo(AlertSeverity.CRITICAL);
        });
    }
}
