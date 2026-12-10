import type { Alert, Asset, CommandType } from '../types/grid';

/**
 * Data-access contract for grid telemetry.
 *
 * UI code depends on this interface only. Sprint 1 used a mock implementation;
 * Sprint 2 swaps in the HTTP client for the Spring Boot API without touching the UI.
 * Every read accepts an AbortSignal, so a component can cancel a request it no longer needs.
 */
export interface TelemetryService {
    /** All monitored assets with their latest telemetry. */
    getAssets(signal?: AbortSignal): Promise<readonly Asset[]>;

    /** Alerts that have not been acknowledged yet. */
    getActiveAlerts(signal?: AbortSignal): Promise<readonly Alert[]>;

    /** Sends an operator command to an asset and returns the updated asset. */
    sendCommand(assetId: string, command: CommandType): Promise<Asset>;

    /** Acknowledges an alert so it leaves the active list; returns the acknowledged alert. */
    acknowledgeAlert(alertId: string): Promise<Alert>;
}
