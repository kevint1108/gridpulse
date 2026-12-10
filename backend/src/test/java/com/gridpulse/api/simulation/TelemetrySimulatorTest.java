package com.gridpulse.api.simulation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.gridpulse.api.alert.AlertEngine;
import com.gridpulse.api.asset.AssetRepository;
import com.gridpulse.api.domain.Asset;
import com.gridpulse.api.domain.AssetStatus;
import com.gridpulse.api.domain.AssetType;
import com.gridpulse.api.domain.GeoPoint;
import com.gridpulse.api.domain.Telemetry;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.TreeMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Unit test without Spring: real model and rules, fake repository, fixed clock. */
class TelemetrySimulatorTest {

    private static final Instant SEEDED_AT = Instant.parse("2026-12-01T00:00:00Z");
    private static final Instant NOW = Instant.parse("2026-12-06T12:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private static final GeoPoint REDLANDS_LOCATION = new GeoPoint(-117.1825, 34.0556);

    private final FakeAssetRepository repository = new FakeAssetRepository();
    private final AlertEngine alerts = new AlertEngine(List.of(), SEEDED_AT);
    private final BreakerRegistry breakers = new BreakerRegistry();

    @BeforeEach
    void seedRepository() {
        repository.save(new Asset("sub-001", "Redlands Central Substation", AssetType.SUBSTATION,
                AssetStatus.NORMAL, REDLANDS_LOCATION, new Telemetry(115, 62, 58, SEEDED_AT)));
        repository.save(new Asset("xfm-101", "Loma Linda Transformer T1", AssetType.TRANSFORMER,
                AssetStatus.CRITICAL, new GeoPoint(-117.2612, 34.0483), new Telemetry(11.9, 108, 112, SEEDED_AT)));
    }

    private TelemetrySimulator simulator(double faultProbability) {
        TelemetryModel model = new TelemetryModel(new SplittableRandom(42), faultProbability);
        AssetProfiles profiles = new AssetProfiles(repository.findAll()); // captured now, like at startup
        return new TelemetrySimulator(repository, model, profiles, breakers, alerts, FIXED_CLOCK);
    }

    private Asset redlands() {
        return repository.findById("sub-001").orElseThrow();
    }

    @Test
    void tickUpdatesEveryAssetAtTheCurrentTimeAndKeepsItsIdentity() {
        simulator(0).tick();

        assertThat(repository.findAll())
                .hasSize(2)
                .allSatisfy(asset -> assertThat(asset.telemetry().recordedAt()).isEqualTo(NOW));
        assertThat(redlands().name()).isEqualTo("Redlands Central Substation");
        assertThat(redlands().location()).isEqualTo(REDLANDS_LOCATION);
    }

    @Test
    void statusAlwaysMatchesTheNewTelemetry() {
        TelemetrySimulator simulator = simulator(0.5);

        for (int tick = 0; tick < 100; tick++) {
            simulator.tick();
            assertThat(repository.findAll()).allSatisfy(asset ->
                    assertThat(asset.status()).isEqualTo(StatusRules.statusFor(asset.telemetry())));
        }
    }

    @Test
    void restoredAssetReturnsToItsOriginalNominalVoltage() {
        TelemetrySimulator simulator = simulator(0); // profiles captured here: Redlands is a 115 kV substation
        repository.save(redlands().withTelemetry(new Telemetry(0, 0, 58, NOW), AssetStatus.OFFLINE));

        for (int tick = 0; tick < 200 && redlands().telemetry().voltageKv() == 0; tick++) {
            simulator.tick();
        }

        assertThat(redlands().telemetry().voltageKv()).isEqualTo(115.0); // not the 69 kV default for substations
        assertThat(redlands().status()).isEqualTo(AssetStatus.NORMAL);
    }

    @Test
    void tickKeepsAlertsInSyncWithTheGrid() {
        TelemetrySimulator simulator = simulator(0);

        simulator.tick(); // Loma Linda is still overloaded and overheated
        assertThat(alerts.activeAlerts())
                .isNotEmpty()
                .allSatisfy(alert -> assertThat(alert.assetId()).isEqualTo("xfm-101"));

        for (int tick = 0; tick < 30; tick++) {
            simulator.tick(); // without faults, everything drifts back to normal
        }
        assertThat(alerts.activeAlerts()).isEmpty();
    }

    @Test
    void openBreakerKeepsTheAssetDeEnergizedUntilAnOperatorClosesIt() {
        TelemetrySimulator simulator = simulator(0);
        breakers.open("sub-001");

        for (int tick = 0; tick < 100; tick++) { // no "crew" restores it, unlike a random outage
            simulator.tick();
            assertThat(redlands().telemetry().voltageKv()).isZero();
            assertThat(redlands().status()).isEqualTo(AssetStatus.OFFLINE);
        }
        assertThat(redlands().telemetry().temperatureC()).isCloseTo(30.0, within(0.5));
    }

    /** Minimal in-memory repository so the test controls exactly which assets exist. */
    private static final class FakeAssetRepository implements AssetRepository {

        private final Map<String, Asset> assets = new TreeMap<>();

        @Override
        public List<Asset> findAll() {
            return List.copyOf(assets.values());
        }

        @Override
        public Optional<Asset> findById(String id) {
            return Optional.ofNullable(assets.get(id));
        }

        @Override
        public void save(Asset asset) {
            assets.put(asset.id(), asset);
        }
    }
}