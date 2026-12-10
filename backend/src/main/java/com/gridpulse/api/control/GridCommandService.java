package com.gridpulse.api.control;

import com.gridpulse.api.alert.AlertEngine;
import com.gridpulse.api.asset.AssetNotFoundException;
import com.gridpulse.api.asset.AssetRepository;
import com.gridpulse.api.domain.Asset;
import com.gridpulse.api.domain.Telemetry;
import com.gridpulse.api.simulation.AssetProfiles;
import com.gridpulse.api.simulation.BreakerRegistry;
import com.gridpulse.api.simulation.StatusRules;
import com.gridpulse.api.simulation.TelemetryModel;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Applies operator commands to the grid. Commands are idempotent: sending one twice has the same effect as once. */
@Service
public class GridCommandService {

    private static final Logger log = LoggerFactory.getLogger(GridCommandService.class);

    private final AssetRepository assets;
    private final AssetProfiles profiles;
    private final BreakerRegistry breakers;
    private final AlertEngine alerts;
    private final Clock clock;

    public GridCommandService(AssetRepository assets, AssetProfiles profiles, BreakerRegistry breakers,
            AlertEngine alerts, Clock clock) {
        this.assets = Objects.requireNonNull(assets, "assets");
        this.profiles = Objects.requireNonNull(profiles, "profiles");
        this.breakers = Objects.requireNonNull(breakers, "breakers");
        this.alerts = Objects.requireNonNull(alerts, "alerts");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /**
     * Executes the command and returns the updated asset.
     *
     * @throws AssetNotFoundException if no asset has this id (mapped to 404)
     */
    public Asset execute(String assetId, CommandType command) {
        Objects.requireNonNull(command, "command");
        // Same lock as TelemetrySimulator.tick(): the simulator can't overwrite this change half-way through.
        synchronized (assets) {
            Asset asset = assets.findById(assetId).orElseThrow(() -> new AssetNotFoundException(assetId));
            Instant now = clock.instant();

            Telemetry telemetry = switch (command) {
                case OPEN_BREAKER -> {
                    breakers.open(assetId);
                    yield new Telemetry(0, 0, asset.telemetry().temperatureC(), now);
                }
                case CLOSE_BREAKER -> breakers.close(assetId)
                        ? TelemetryModel.nominal(profiles.profileFor(asset), now)
                        : asset.telemetry(); // breaker was already closed: nothing to do
                case RESET -> {
                    breakers.close(assetId);
                    yield TelemetryModel.nominal(profiles.profileFor(asset), now);
                }
            };

            Asset updated = asset.withTelemetry(telemetry, StatusRules.statusFor(telemetry));
            assets.save(updated);
            alerts.evaluate(updated, now);
            log.info("Command {} on {} ({}): {} -> {}", command, asset.name(), assetId, asset.status(), updated.status());
            return updated;
        }
    }
}
