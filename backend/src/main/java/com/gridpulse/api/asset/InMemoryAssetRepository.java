package com.gridpulse.api.asset;

import com.gridpulse.api.domain.Asset;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentNavigableMap;
import java.util.concurrent.ConcurrentSkipListMap;
import org.springframework.stereotype.Repository;

/**
 * Thread-safe, in-memory asset storage.
 * The simulator (a background thread, US-6) and HTTP requests (request threads)
 * read and write it at the same time.
 */
@Repository
class InMemoryAssetRepository implements AssetRepository {

    /** Sorted by id: safe for concurrent use AND gives the API a stable order. */
    private final ConcurrentNavigableMap<String, Asset> assetsById = new ConcurrentSkipListMap<>();

    /** Used by Spring: starts with the Redlands seed data. */
    InMemoryAssetRepository() {
        this(SeedData.initialAssets(Instant.now()));
    }

    /** Used by tests: starts from a known set of assets. */
    InMemoryAssetRepository(List<Asset> initialAssets) {
        initialAssets.forEach(this::save);
    }

    @Override
    public List<Asset> findAll() {
        // A snapshot: callers can't modify our storage, and later writes don't change their list.
        return List.copyOf(assetsById.values());
    }

    @Override
    public Optional<Asset> findById(String id) {
        return Optional.ofNullable(assetsById.get(id));
    }

    @Override
    public void save(Asset asset) {
        Objects.requireNonNull(asset, "asset");
        assetsById.put(asset.id(), asset);
    }
}