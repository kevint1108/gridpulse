package com.gridpulse.api.alert;

import com.gridpulse.api.asset.AssetRepository;
import com.gridpulse.api.domain.Alert;
import com.gridpulse.api.domain.AlertSeverity;
import com.gridpulse.api.domain.Asset;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Keeps the list of active alerts in sync with the grid.
 * For each asset and condition: raise when a threshold is crossed, keep (no duplicates) while it stays,
 * replace when the severity changes, and clear when the asset recovers.
 */
@Component
public class AlertEngine {

    private static final Logger log = LoggerFactory.getLogger(AlertEngine.class);

    /** Most urgent first: CRITICAL before WARNING, then newest first, then id for a stable order. */
    static final Comparator<Alert> MOST_URGENT_FIRST = Comparator
            .comparing((Alert alert) -> alert.severity() == AlertSeverity.CRITICAL ? 0 : 1)
            .thenComparing(Alert::raisedAt, Comparator.reverseOrder())
            .thenComparing(Alert::id);

    /** De-duplication key: at most one active alert per asset and condition. */
    private record Key(String assetId, AlertCondition condition) {
    }

    private final Map<Key, Alert> active = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);

    /** Used by Spring: raises alerts for the seed data right away, so the panel is never empty at startup. */
    @Autowired
    public AlertEngine(AssetRepository assets, Clock clock) {
        this(assets.findAll(), clock.instant());
    }

    /** Used by tests: starts from a known set of assets. */
    public AlertEngine(List<Asset> initialAssets, Instant now) {
        initialAssets.forEach(asset -> evaluate(asset, now));
    }

    /**
     * Brings this asset's alerts up to date with its latest telemetry.
     * Synchronized: the simulator thread writes while HTTP threads read.
     */
    public synchronized void evaluate(Asset asset, Instant now) {
        Objects.requireNonNull(asset, "asset");
        Objects.requireNonNull(now, "now");

        Map<AlertCondition, Breach> breaches = new EnumMap<>(AlertCondition.class);
        AlertRules.breachesFor(asset.telemetry()).forEach(breach -> breaches.put(breach.condition(), breach));

        for (AlertCondition condition : AlertCondition.values()) {
            Key key = new Key(asset.id(), condition);
            Alert existing = active.get(key);
            Breach breach = breaches.get(condition);

            if (breach == null) {
                if (existing != null) {
                    active.remove(key);
                    log.info("Cleared {} on {} ({})", condition, asset.id(), existing.id());
                }
            } else if (existing == null || existing.severity() != breach.severity()) {
                Alert raised = new Alert("alt-" + nextId.getAndIncrement(), asset.id(),
                        breach.severity(), breach.message(), now, false);
                active.put(key, raised);
                log.info("Raised {} {} on {}: {}", raised.severity(), condition, asset.id(), raised.message());
            }
            // else: same condition, same severity -> keep the existing alert (no duplicates).
        }
    }

    /**
     * Marks an active alert as acknowledged, so it leaves the active list (US-8).
     * Idempotent: acknowledging twice returns the same acknowledged alert.
     * The alert stays tracked, so the same condition does not raise it again; a new severity raises a new alert.
     *
     * @return the acknowledged alert, or empty if no active alert has this id
     */
    public synchronized Optional<Alert> acknowledge(String alertId) {
        for (Map.Entry<Key, Alert> entry : active.entrySet()) {
            if (entry.getValue().id().equals(alertId)) {
                Alert acknowledged = entry.getValue().acknowledge();
                active.put(entry.getKey(), acknowledged);
                log.info("Acknowledged {} on {}", alertId, acknowledged.assetId());
                return Optional.of(acknowledged);
            }
        }
        return Optional.empty();
    }

    /** Active, unacknowledged alerts, most urgent first. An immutable snapshot. */
    public List<Alert> activeAlerts() {
        return active.values().stream()
                .filter(alert -> !alert.acknowledged())
                .sorted(MOST_URGENT_FIRST)
                .toList();
    }
}
