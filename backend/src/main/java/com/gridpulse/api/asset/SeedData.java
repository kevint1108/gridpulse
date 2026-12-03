package com.gridpulse.api.asset;

import com.gridpulse.api.domain.Asset;
import com.gridpulse.api.domain.AssetStatus;
import com.gridpulse.api.domain.AssetType;
import com.gridpulse.api.domain.GeoPoint;
import com.gridpulse.api.domain.Telemetry;
import java.time.Instant;
import java.util.List;

/**
 * Fictional distribution grid around Redlands, California.
 * Same 8 assets as the frontend mock (mockData.ts), so the UI looks identical
 * when it switches to the live API.
 */
final class SeedData {

    private SeedData() {
        // Utility class: no instances.
    }

    static List<Asset> initialAssets(Instant now) {
        return List.of(
                asset("sub-001", "Redlands Central Substation", AssetType.SUBSTATION, AssetStatus.NORMAL,
                        -117.1825, 34.0556, 115, 62, 58, now),
                asset("sub-002", "San Bernardino West Substation", AssetType.SUBSTATION, AssetStatus.WARNING,
                        -117.2898, 34.1083, 112.4, 91, 84, now),
                asset("sub-003", "Yucaipa East Substation", AssetType.SUBSTATION, AssetStatus.NORMAL,
                        -117.0431, 34.0336, 69, 48, 52, now),
                asset("xfm-101", "Loma Linda Transformer T1", AssetType.TRANSFORMER, AssetStatus.CRITICAL,
                        -117.2612, 34.0483, 11.9, 108, 112, now),
                asset("xfm-102", "Highland Transformer T4", AssetType.TRANSFORMER, AssetStatus.NORMAL,
                        -117.2086, 34.1283, 12.47, 55, 61, now),
                asset("xfm-103", "Mentone Transformer T2", AssetType.TRANSFORMER, AssetStatus.OFFLINE,
                        -117.134, 34.07, 0, 0, 21, now),
                asset("fdr-201", "Colton Feeder F7", AssetType.FEEDER, AssetStatus.WARNING,
                        -117.3137, 34.0739, 12.1, 88, 47, now),
                asset("fdr-202", "University Feeder F3", AssetType.FEEDER, AssetStatus.NORMAL,
                        -117.1636, 34.0631, 12.47, 41, 39, now));
    }

    private static Asset asset(
            String id, String name, AssetType type, AssetStatus status,
            double longitude, double latitude,
            double voltageKv, double loadPercent, double temperatureC,
            Instant now) {
        return new Asset(
                id, name, type, status,
                new GeoPoint(longitude, latitude),
                new Telemetry(voltageKv, loadPercent, temperatureC, now));
    }
}