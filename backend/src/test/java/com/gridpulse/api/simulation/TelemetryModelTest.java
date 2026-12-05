package com.gridpulse.api.simulation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import com.gridpulse.api.domain.AssetStatus;
import com.gridpulse.api.domain.Telemetry;
import com.gridpulse.api.simulation.TelemetryModel.Fault;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TelemetryModelTest {

    private static final Instant NOW = Instant.parse("2026-12-05T12:00:00Z");
    private static final long SEED = 42;
    private static final AssetProfile TRANSFORMER = new AssetProfile(12.47, 55);
    private static final AssetProfile SUBSTATION = new AssetProfile(115, 60);
    private static final Telemetry HEALTHY = new Telemetry(115, 60, 57, NOW);

    // --- helpers ---

    private static TelemetryModel model(double faultProbability) {
        return new TelemetryModel(new SplittableRandom(SEED), faultProbability);
    }

    private static List<Telemetry> run(TelemetryModel model, Telemetry start, AssetProfile profile, int ticks) {
        List<Telemetry> readings = new ArrayList<>();
        Telemetry current = start;
        for (int i = 0; i < ticks; i++) {
            current = model.next(current, profile, NOW);
            readings.add(current);
        }
        return readings;
    }

    // --- configuration ---

    @ParameterizedTest
    @ValueSource(doubles = {-0.1, 1.5})
    void rejectsFaultProbabilityOutsideZeroToOne(double faultProbability) {
        assertThatThrownBy(() -> new TelemetryModel(new SplittableRandom(SEED), faultProbability))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // --- normal operation ---

    @Test
    void sameSeedProducesTheSameReadings() {
        assertThat(run(model(0.5), HEALTHY, SUBSTATION, 50))
                .isEqualTo(run(model(0.5), HEALTHY, SUBSTATION, 50));
    }

    @Test
    void withoutFaultsAnOverloadedAssetRecoversToNormal() {
        Telemetry overloaded = new Telemetry(11.9, 108, 112, NOW); // Loma Linda seed values

        Telemetry last = run(model(0), overloaded, TRANSFORMER, 30).getLast();

        assertThat(StatusRules.statusFor(last)).isEqualTo(AssetStatus.NORMAL);
        assertThat(last.loadPercent()).isCloseTo(55.0, within(10.0));
    }

    @Test
    void readingsStayWithinPhysicalLimitsEvenWithFrequentFaults() {
        List<Telemetry> readings = run(model(0.5), HEALTHY, SUBSTATION, 1000);

        assertThat(readings).allSatisfy(reading -> {
            assertThat(reading.loadPercent()).isBetween(0.0, TelemetryModel.MAX_LOAD_PERCENT);
            assertThat(reading.recordedAt()).isEqualTo(NOW);
            if (reading.voltageKv() > 0) {
                assertThat(reading.voltageKv()).isCloseTo(115.0, within(115 * 0.05));
            }
        });
    }

    @Test
    void offlineAssetStaysDeEnergizedUntilACrewRestoresIt() {
        List<Telemetry> readings = run(model(0), new Telemetry(0, 0, 21, NOW), TRANSFORMER, 100);

        Telemetry firstEnergized = readings.stream()
                .filter(reading -> reading.voltageKv() > 0)
                .findFirst()
                .orElseThrow();

        assertThat(firstEnergized.voltageKv()).isEqualTo(12.47);
        assertThat(firstEnergized.loadPercent()).isEqualTo(55.0);
        assertThat(readings.subList(0, readings.indexOf(firstEnergized)))
                .allSatisfy(reading -> assertThat(reading.loadPercent()).isZero());
    }

    // --- faults (deterministic, no randomness needed) ---

    @Test
    void overloadAddsALoadSpike() {
        Telemetry faulted = TelemetryModel.applyFault(Fault.OVERLOAD, HEALTHY);

        assertThat(faulted.loadPercent()).isEqualTo(105.0);
        assertThat(faulted.temperatureC()).isEqualTo(57.0);
        assertThat(StatusRules.statusFor(faulted)).isEqualTo(AssetStatus.CRITICAL);
    }

    @Test
    void overloadNeverExceedsTheMaximumLoad() {
        Telemetry faulted = TelemetryModel.applyFault(Fault.OVERLOAD, new Telemetry(115, 130, 80, NOW));

        assertThat(faulted.loadPercent()).isEqualTo(TelemetryModel.MAX_LOAD_PERCENT);
    }

    @Test
    void overheatRaisesTemperatureWithoutChangingLoad() {
        Telemetry faulted = TelemetryModel.applyFault(Fault.OVERHEAT, HEALTHY);

        assertThat(faulted.loadPercent()).isEqualTo(60.0);
        assertThat(faulted.temperatureC()).isEqualTo(97.0);
        assertThat(StatusRules.statusFor(faulted)).isEqualTo(AssetStatus.WARNING);
    }

    @Test
    void outageCutsVoltageAndLoad() {
        Telemetry faulted = TelemetryModel.applyFault(Fault.OUTAGE, HEALTHY);

        assertThat(faulted.voltageKv()).isZero();
        assertThat(faulted.loadPercent()).isZero();
        assertThat(StatusRules.statusFor(faulted)).isEqualTo(AssetStatus.OFFLINE);
    }
}