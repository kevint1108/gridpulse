import type { Alert, Asset, CommandType } from '../../types/grid';
import type { TelemetryService } from '../telemetryService';
import { MOCK_ALERTS, MOCK_ASSETS } from './mockData';

interface MockTelemetryOptions {
    /** Simulated network delay, so loading states are visible during development. */
    readonly latencyMs?: number;
}

const delay = (ms: number): Promise<void> =>
    new Promise(resolve => setTimeout(resolve, ms));

/** In-memory stand-in for the API: useful offline and for demos without the backend. */
export function createMockTelemetryService(
    { latencyMs = 400 }: MockTelemetryOptions = {},
): TelemetryService {
    let assets: readonly Asset[] = MOCK_ASSETS;
    let alerts: readonly Alert[] = MOCK_ALERTS;

    return {
        async getAssets() {
            await delay(latencyMs);
            return assets;
        },

        async getActiveAlerts() {
            await delay(latencyMs);
            return alerts.filter((alert) => !alert.acknowledged);
        },

        async sendCommand(assetId: string, command: CommandType) {
            await delay(latencyMs);
            const asset = assets.find((candidate) => candidate.id === assetId);
            if (!asset) throw new Error(`No asset with id '${assetId}'`);

            const offline = command === 'OPEN_BREAKER';
            const updated: Asset = {
                ...asset,
                status: offline ? 'OFFLINE' : 'NORMAL',
                telemetry: {
                    ...asset.telemetry,
                    voltageKv: offline ? 0 : asset.telemetry.voltageKv || 12.47,
                    loadPercent: offline ? 0 : 50,
                    recordedAt: new Date().toISOString(),
                },
            };
            assets = assets.map((candidate) => (candidate.id === assetId ? updated : candidate));
            return updated;
        },

        async acknowledgeAlert(alertId: string) {
            await delay(latencyMs);
            const alert = alerts.find((candidate) => candidate.id === alertId);
            if (!alert) throw new Error(`No active alert with id '${alertId}'`);

            const acknowledged: Alert = { ...alert, acknowledged: true };
            alerts = alerts.map((candidate) => (candidate.id === alertId ? acknowledged : candidate));
            return acknowledged;
        },
    };
}
