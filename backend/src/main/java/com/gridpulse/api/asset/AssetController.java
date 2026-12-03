package com.gridpulse.api.asset;

import com.gridpulse.api.domain.Asset;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Read-only REST API for grid assets. */
@RestController
@RequestMapping("/api/v1/assets")
class AssetController {

    private final AssetRepository assets;

    /** Constructor injection: Spring passes in the AssetRepository bean. */
    AssetController(AssetRepository assets) {
        this.assets = assets;
    }

    /** GET /api/v1/assets → all assets, sorted by id. */
    @GetMapping
    List<Asset> findAll() {
        return assets.findAll();
    }

    /** GET /api/v1/assets/{id} → one asset, or 404 if it does not exist. */
    @GetMapping("/{id}")
    Asset findById(@PathVariable String id) {
        return assets.findById(id).orElseThrow(() -> new AssetNotFoundException(id));
    }
}