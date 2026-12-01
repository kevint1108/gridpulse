import type { Alert, Asset} from '../types/grid';

/**
 * Data-access contract for grid telemetry.
 * 
 * UI code depends on this interface only. Sprint 1 uses a mock implementation;
 * Sprint 2 swaps in the HTTP client for the Spring Boot API without touching the UI. 
 */
export interface TelemetryService {
    /** All monitored assets with their latest telemetry. */
    getAssets(): Promise<readonly Asset[]>;

    /** Alerts that have not been acknowledge yet. */
    getActiveAlerts(): Promise<readonly Alert[]>;
}