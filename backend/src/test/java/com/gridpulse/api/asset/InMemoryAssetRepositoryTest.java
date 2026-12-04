package com.gridpulse.api.asset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gridpulse.api.domain.Asset;
import com.gridpulse.api.domain.AssetStatus;
import com.gridpulse.api.domain.AssetType;
import com.gridpulse.api.domain.GeoPoint;
import com.gridpulse.api.domain.Telemetry;
import com.gridpulse.api.simulation.StatusRules;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class InMemoryAssetRepositoryTest {

    /** A fixed time keeps every test run identical (no Instant.now()). */
    private static final Instant NOW = Instant.parse("2026-12-01T09:00:00Z");

    /** Builds a minimal valid asset; only id and status matter for these tests. */
    private static Asset asset(String id, AssetStatus status) {
        return new Asset(id, "Asset " + id, AssetType.FEEDER, status,
                new GeoPoint(-117.18, 34.05),
                new Telemetry(12.47, 50, 40, NOW));
    }

    @Test
    void defaultConstructorLoadsTheEightRedlandsAssets() {
        var repository = new InMemoryAssetRepository();

        assertThat(repository.findAll()).hasSize(8);
        assertThat(repository.findById("xfm-101"))
                .get()
                .extracting(Asset::status)
                .isEqualTo(AssetStatus.CRITICAL);
    }

    @Test
    void findAllReturnsAssetsSortedById() {
        var repository = new InMemoryAssetRepository(List.of(
                asset("b", AssetStatus.NORMAL),
                asset("a", AssetStatus.NORMAL),
                asset("c", AssetStatus.NORMAL)));

        assertThat(repository.findAll())
                .extracting(Asset::id)
                .containsExactly("a", "b", "c");
    }

    @Test
    void findByIdReturnsEmptyForUnknownId() {
        var repository = new InMemoryAssetRepository(List.of());

        assertThat(repository.findById("does-not-exist")).isEmpty();
    }

    @Test
    void saveReplacesAnAssetWithTheSameId() {
        var repository = new InMemoryAssetRepository(List.of(asset("a", AssetStatus.NORMAL)));

        repository.save(asset("a", AssetStatus.CRITICAL));

        assertThat(repository.findAll()).hasSize(1);
        assertThat(repository.findById("a"))
                .get()
                .extracting(Asset::status)
                .isEqualTo(AssetStatus.CRITICAL);
    }

    @Test
    void findAllReturnsAnImmutableSnapshot() {
        var repository = new InMemoryAssetRepository(List.of(asset("a", AssetStatus.NORMAL)));
        List<Asset> snapshot = repository.findAll();

        repository.save(asset("b", AssetStatus.NORMAL));

        // Later writes don't change a snapshot the caller already holds...
        assertThat(snapshot).hasSize(1);
        // ...and callers can't modify the store through it.
        assertThatThrownBy(() -> snapshot.add(asset("c", AssetStatus.NORMAL)))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void seedDataStatusesMatchTheThresholdRules() {
        var repository = new InMemoryAssetRepository();

        assertThat(repository.findAll())
                .allSatisfy(asset -> assertThat(asset.status())
                        .as("status of %s", asset.id())
                        .isEqualTo(StatusRules.statusFor(asset.telemetry())));
    }
}
