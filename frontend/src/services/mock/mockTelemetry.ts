import type { TelemetryService } from '../telemetryService';
import {MOCK_ALERTS, MOCK_ASSETS } from './mockData';

interface MockTelemetryOptions {
    /** Simulated network delay, so loading states are visible during developement. */
    readonly latencyMs?: number;
}

const delay = (ms: number): Promise<void> => 
    new Promise(resolve => setTimeout(resolve, ms));

export function createMockTelemetryService(
    {latencyMs = 400 }: MockTelemetryOptions = {},
): TelemetryService {
    return {
        async getAssets() {
            await delay(latencyMs);
            return MOCK_ASSETS;
        },

        async getActiveAlerts() {
            await delay(latencyMs);
            return MOCK_ALERTS.filter((alert) => !alert.acknowledged);
        }
    }
};