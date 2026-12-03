package com.gridpulse.api.asset;

/** Thrown when a requested asset id does not exist. Mapped to HTTP 404 by ApiExceptionHandler. */
public class AssetNotFoundException extends RuntimeException {

    private final String assetId;

    public AssetNotFoundException(String assetId) {
        super("No asset with id '" + assetId + "'");
        this.assetId = assetId;
    }

    public String assetId() {
        return assetId;
    }
}