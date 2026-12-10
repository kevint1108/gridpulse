package com.gridpulse.api.simulation;

import com.gridpulse.api.alert.AlertEngine;
import com.gridpulse.api.asset.AssetRepository;
import com.gridpulse.api.domain.Asset;
import com.gridpulse.api.domain.AssetStatus;
import com.gridpulse.api.domain.Telemetry;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduled job that moves every asset one step forward in time.
 * Thin "imperative shell": all the real logic lives in TelemetryModel, StatusRules and AlertEngine.
 */
@Component
@ConditionalOnProperty(prefix = "gridpulse.simulator", name = "enabled", havingValue = "true", matchIfMissing = true)
public class TelemetrySimulator {

    private static final Logger log = LoggerFactory.getLogger(TelemetrySimulator.class);

    private final AssetRepository repository;
    private final TelemetryModel model;
    private final AssetProfiles profiles;
    private final BreakerRegistry breakers;
    private final AlertEngine alerts;
    private final Clock clock;

    public TelemetrySimulator(AssetRepository repository, TelemetryModel model, AssetProfiles profiles,
            BreakerRegistry breakers, AlertEngine alerts, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.model = Objects.requireNonNull(model, "model");
        this.profiles = Objects.requireNonNull(profiles, "profiles");
        this.breakers = Objects.requireNonNull(breakers, "breakers");
        this.alerts = Objects.requireNonNull(alerts, "alerts");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Scheduled(
            fixedRateString = "${gridpulse.simulator.interval-ms:3000}",
            initialDelayString = "${gridpulse.simulator.interval-ms:3000}")
    public void tick() {
        Instant now = clock.instant();
        // Same lock as GridCommandService: a tick never overwrites an operator command half-way through.
        synchronized (repository) {
            for (Asset asset : repository.findAll()) {
                Telemetry next = breakers.isOpen(asset.id())
                        ? model.deEnergized(asset.telemetry(), now) // operator opened the breaker: stay off
                        : model.next(asset.telemetry(), profiles.profileFor(asset), now);
                AssetStatus status = StatusRules.statusFor(next);

                if (status != asset.status()) {
                    log.info("{} ({}) changed {} -> {}", asset.name(), asset.id(), asset.status(), status);
                }
                Asset updated = asset.withTelemetry(next, status);
                repository.save(updated);
                alerts.evaluate(updated, now);
            }
        }
    }
}
