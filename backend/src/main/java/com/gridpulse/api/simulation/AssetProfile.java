package com.gridpulse.api.simulation;

import com.gridpulse.api.domain.Asset;
import com.gridpulse.api.domain.AssetType;
import java.util.List;

/**
 * The "normal" operating point an asset drifts around in the simulation.
 * Derived once from the seed data, so the simulator never has to guess.
 */
public record AssetProfile(double nominalVoltageKv, double baselineLoadPercent) {

    /** Standard voltage levels used in the Redlands grid (sub-transmission and distribution). */
    static final List<Double> STANDARD_VOLTAGES_KV = List.of(115.0, 69.0, 12.47);

    public AssetProfile {
        if (nominalVoltageKv <= 0) {
            throw new IllegalArgumentException("nominalVoltageKv must be positive");
        }
        if (baselineLoadPercent < 0 || baselineLoadPercent > 100) {
            throw new IllegalArgumentException("baselineLoadPercent must be between 0 and 100");
        }
    }

    /** Builds the profile from an asset's current state (normally the seed data). */
    public static AssetProfile of(Asset asset) {
        double voltageKv = asset.telemetry().voltageKv();
        double nominal = voltageKv > 0
                ? nearestStandardVoltage(voltageKv)
                : defaultVoltageFor(asset.type());
        return new AssetProfile(nominal, baselineLoadFor(asset.type()));
    }

    /** Snaps a measured voltage to the closest standard level, e.g. 112.4 -> 115, 11.9 -> 12.47. */
    static double nearestStandardVoltage(double voltageKv) {
        double best = STANDARD_VOLTAGES_KV.get(0);
        for (double candidate : STANDARD_VOLTAGES_KV) {
            if (Math.abs(candidate - voltageKv) < Math.abs(best - voltageKv)) {
                best = candidate;
            }
        }
        return best;
    }

    /** Used when an asset starts offline (0 kV) and we cannot read its level. */
    private static double defaultVoltageFor(AssetType type) {
        return switch (type) {
            case SUBSTATION -> 69.0;
            case TRANSFORMER, FEEDER -> 12.47;
        };
    }

    private static double baselineLoadFor(AssetType type) {
        return switch (type) {
            case SUBSTATION -> 60.0;
            case TRANSFORMER -> 55.0;
            case FEEDER -> 50.0;
        };
    }
}