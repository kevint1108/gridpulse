package com.gridpulse.api.domain;

/** WGS84 coordinates in decimal degrees. Field names match the frontend GeoPoint. */
public record GeoPoint(double longitude, double latitude) {
    
    /** Compact constructor: runs on every construction, so an invalid point can never exist */
    public GeoPoint {
        if (longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException("longitude out of range [-180, 180]: " + longitude);
        }
        if (latitude < -90 || latitude > 90) {
            throw new IllegalArgumentException("latitude out of range [-90, 90]: " + latitude);
        }
    }
}
