package com.gridpulse.api.domain;

import java.util.Objects;

/** A piece of grid equipment and its latest telemetry. Mirrors the frontend Asset interface. */
public record Asset(
        String id,
        String name,
        AssetType type,
        AssetStatus status,
        GeoPoint location,
        Telemetry telemetry) {

    public Asset {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(telemetry, "telemetry");
        if (id.isBlank()) {
            throw new IllegalArgumentException("id must not be blank");
        }
    }

    /**
     * Records are immutable, so "updating" an asset returns a new one,
     * just like { ...asset, status } in React. Used by the simulator (US-6).
     */
    public Asset withTelemetry(Telemetry newTelemetry, AssetStatus newStatus) {
        return new Asset(id, name, type, newStatus, location, newTelemetry);
    }
}