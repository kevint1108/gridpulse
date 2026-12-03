package com.gridpulse.api.domain;

/**
 * Operational status of a grid asset, ordered from healthiest to least available.
 * Serialized to JSON as its name ("NORMAL", "WARNING", ...), matching the frontend
 * union type AssetStatus exactly.
 */
public enum AssetStatus {
    NORMAL,
    WARNING,
    CRITICAL,
    OFFLINE
}