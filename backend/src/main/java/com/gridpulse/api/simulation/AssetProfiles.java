package com.gridpulse.api.simulation;

import com.gridpulse.api.asset.AssetRepository;
import com.gridpulse.api.domain.Asset;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Each asset's normal operating point, captured once from the seed data at startup.
 * Shared by the simulator and the command service, so both agree on what "normal" means.
 */
@Component
public class AssetProfiles {

    private final Map<String, AssetProfile> byAssetId;

    @Autowired
    public AssetProfiles(AssetRepository assets) {
        this(assets.findAll());
    }

    /** Used by tests: profiles for a known set of assets. */
    public AssetProfiles(List<Asset> initialAssets) {
        this.byAssetId = initialAssets.stream()
                .collect(Collectors.toUnmodifiableMap(Asset::id, AssetProfile::of));
    }

    /** The profile captured at startup, or one derived from the asset if it was not known then. */
    public AssetProfile profileFor(Asset asset) {
        AssetProfile profile = byAssetId.get(asset.id());
        return profile != null ? profile : AssetProfile.of(asset);
    }
}
