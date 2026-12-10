package com.gridpulse.api.alert;

import static org.assertj.core.api.Assertions.assertThat;

import com.gridpulse.api.domain.Alert;
import com.gridpulse.api.domain.AlertSeverity;
import com.gridpulse.api.domain.Asset;
import com.gridpulse.api.domain.AssetStatus;
import com.gridpulse.api.domain.AssetType;
import com.gridpulse.api.domain.GeoPoint;
import com.gridpulse.api.domain.Telemetry;
import com.gridpulse.api.simulation.StatusRules;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class AlertEngineTest {

    private static final Instant T0 = Instant.parse("2026-12-06T12:00:00Z");
    private static final Instant T1 = T0.plusSeconds(3);
    private static final Instant T2 = T0.plusSeconds(6);

    /** Colton Feeder with the given readings; status derived exactly like the simulator does. */
    private static Asset colton(double loadPercent, double temperatureC) {
        Telemetry telemetry = new Telemetry(12.47, loadPercent, temperatureC, T0);
        return new Asset("fdr-201", "Colton Feeder F7", AssetType.FEEDER, StatusRules.statusFor(telemetry),
                new GeoPoint(-117.3137, 34.0739), telemetry);
    }

    private static AlertEngine emptyEngine() {
        return new AlertEngine(List.of(), T0);
    }

    @Test
    void raisesAnAlertWhenAnAssetCrossesAThreshold() {
        AlertEngine engine = emptyEngine();

        engine.evaluate(colton(88, 47), T1);

        assertThat(engine.activeAlerts()).singleElement().satisfies(alert -> {
            assertThat(alert.assetId()).isEqualTo("fdr-201");
            assertThat(alert.severity()).isEqualTo(AlertSeverity.WARNING);
            assertThat(alert.message()).contains("Load 88.0%");
            assertThat(alert.raisedAt()).isEqualTo(T1);
            assertThat(alert.acknowledged()).isFalse();
        });
    }

    @Test
    void doesNotDuplicateAnAlertWhileTheConditionPersists() {
        AlertEngine engine = emptyEngine();
        engine.evaluate(colton(88, 47), T1);
        Alert first = engine.activeAlerts().getFirst();

        engine.evaluate(colton(90, 48), T2); // still WARNING overload

        assertThat(engine.activeAlerts()).containsExactly(first); // same id, original raisedAt
    }

    @Test
    void replacesTheAlertWhenSeverityEscalates() {
        AlertEngine engine = emptyEngine();
        engine.evaluate(colton(88, 47), T1);
        String warningId = engine.activeAlerts().getFirst().id();

        engine.evaluate(colton(104, 50), T2);

        assertThat(engine.activeAlerts()).singleElement().satisfies(alert -> {
            assertThat(alert.severity()).isEqualTo(AlertSeverity.CRITICAL);
            assertThat(alert.id()).isNotEqualTo(warningId);
            assertThat(alert.raisedAt()).isEqualTo(T2);
        });
    }

    @Test
    void clearsAlertsWhenTheAssetReturnsToNormal() {
        AlertEngine engine = emptyEngine();
        engine.evaluate(colton(104, 107), T1); // overload + overheat
        assertThat(engine.activeAlerts()).hasSize(2);

        engine.evaluate(colton(50, 45), T2);

        assertThat(engine.activeAlerts()).isEmpty();
    }

    @Test
    void tracksEachConditionIndependently() {
        AlertEngine engine = emptyEngine();
        engine.evaluate(colton(104, 107), T1);

        engine.evaluate(colton(60, 107), T2); // load recovered, still overheated

        assertThat(engine.activeAlerts()).singleElement()
                .extracting(Alert::message).asString().startsWith("Temperature");
    }

    @Test
    void raisesAlertsForTheSeedDataAtStartupMostUrgentFirst() {
        Telemetry overloaded = new Telemetry(11.9, 108, 112, T0);
        Telemetry offline = new Telemetry(0, 0, 21, T0);
        Telemetry warning = new Telemetry(112.4, 91, 84, T0);
        List<Asset> seed = List.of(
                new Asset("sub-002", "San Bernardino West Substation", AssetType.SUBSTATION, AssetStatus.WARNING,
                        new GeoPoint(-117.2898, 34.1083), warning),
                new Asset("xfm-101", "Loma Linda Transformer T1", AssetType.TRANSFORMER, AssetStatus.CRITICAL,
                        new GeoPoint(-117.2612, 34.0483), overloaded),
                new Asset("xfm-103", "Mentone Transformer T2", AssetType.TRANSFORMER, AssetStatus.OFFLINE,
                        new GeoPoint(-117.134, 34.07), offline));

        List<Alert> alerts = new AlertEngine(seed, T0).activeAlerts();

        assertThat(alerts).extracting(Alert::severity).containsExactly(
                AlertSeverity.CRITICAL, AlertSeverity.CRITICAL, AlertSeverity.CRITICAL, AlertSeverity.WARNING);
        assertThat(alerts).extracting(Alert::assetId).containsExactlyInAnyOrder(
                "xfm-101", "xfm-101", "xfm-103", "sub-002");
        assertThat(alerts).extracting(Alert::id).doesNotHaveDuplicates();
    }

    @Test
    void acknowledgedAlertLeavesTheActiveListAndIsNotRaisedAgain() {
        AlertEngine engine = emptyEngine();
        engine.evaluate(colton(88, 47), T1);
        String id = engine.activeAlerts().getFirst().id();

        assertThat(engine.acknowledge(id)).hasValueSatisfying(alert -> assertThat(alert.acknowledged()).isTrue());
        engine.evaluate(colton(90, 48), T2); // same condition, same severity

        assertThat(engine.activeAlerts()).isEmpty();
    }

    @Test
    void acknowledgingIsIdempotent() {
        AlertEngine engine = emptyEngine();
        engine.evaluate(colton(88, 47), T1);
        String id = engine.activeAlerts().getFirst().id();

        Alert first = engine.acknowledge(id).orElseThrow();
        Alert second = engine.acknowledge(id).orElseThrow();

        assertThat(second).isEqualTo(first);
    }

    @Test
    void escalationAfterAcknowledgeRaisesANewActiveAlert() {
        AlertEngine engine = emptyEngine();
        engine.evaluate(colton(88, 47), T1);
        engine.acknowledge(engine.activeAlerts().getFirst().id());

        engine.evaluate(colton(104, 50), T2); // WARNING -> CRITICAL: the operator must see this

        assertThat(engine.activeAlerts()).singleElement()
                .extracting(Alert::severity).isEqualTo(AlertSeverity.CRITICAL);
    }

    @Test
    void acknowledgingAnUnknownAlertReturnsEmpty() {
        assertThat(emptyEngine().acknowledge("alt-999")).isEmpty();
    }
}
