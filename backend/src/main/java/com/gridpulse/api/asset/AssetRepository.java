package com.gridpulse.api.asset;

import com.gridpulse.api.domain.Asset;
import java.util.List;
import java.util.Optional;

/**
 * Storage for grid assets. Callers never know where assets live
 * (memory today, a database later): same idea as TelemetryService on the frontend.
 */
public interface AssetRepository {

    /** All assets, in a stable order. The returned list is an immutable snapshot. */
    List<Asset> findAll();

    /** The asset with this id, or Optional.empty() if there is none. Never null. */
    Optional<Asset> findById(String id);

    /** Inserts the asset, or replaces the existing one with the same id. */
    void save(Asset asset);
}