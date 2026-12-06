package com.gridpulse.api.simulation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gridpulse.api.domain.Asset;
import com.gridpulse.api.domain.AssetStatus;
import com.gridpulse.api.domain.AssetType;
import com.gridpulse.api.domain.GeoPoint;
import com.gridpulse.api.domain.Telemetry;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AssetProfileTest {

    @ParameterizedTest
    @CsvSource({
        "115,   115",
        "112.4, 115",
        "69,    69",
        "12.47, 12.47",
        "11.9,  12.47",
        "12.1,  12.47",
    })
    void snapsMeasuredVoltageToNearestStandardLevel(double measuredKv, double expectedKv) {
        assertThat(AssetProfile.nearestStandardVoltage(measuredKv)).isEqualTo(expectedKv);
    }

    @Test
    void offlineAssetGetsTheDefaultVoltageForItsType() {
        Asset mentone = new Asset(
                "xfm-103", "Mentone Transformer T2", AssetType.TRANSFORMER, AssetStatus.OFFLINE,
                new GeoPoint(-117.134, 34.07),
                new Telemetry(0, 0, 21, Instant.parse("2026-12-05T12:00:00Z")));

        assertThat(AssetProfile.of(mentone)).isEqualTo(new AssetProfile(12.47, 55));
    }

    @Test
    void rejectsBaselineLoadAbove100Percent() {
        assertThatThrownBy(() -> new AssetProfile(12.47, 120))
                .isInstanceOf(IllegalArgumentException.class);
    }
}