import type { Alert, Asset } from '../../types/grid';

/**
 *  Fictional distribution grid around Redlands, California.
 * All names, IDs and readings are invented for demo purposes.
 *
 * Voltage levels follow common US practice:
 *   115 kV / 69 kV  -> sub-transmission substations
 *   12.47 kV        -> distribution transformers and feeders
 */
const RECORDED_AT = '2026-11-30T09:00:00Z';

export const MOCK_ASSETS: readonly Asset[] = [
    {
        id: 'sub-001',
        name: 'Redlands Central Substation',
        type: 'SUBSTATION',
        status: 'NORMAL',
        location: { longitude: -117.1825, latitude: 34.0556 },
        telemetry: { voltageKv: 115, loadPercent: 62, temperatureC: 58, recordedAt: RECORDED_AT },
    },
    {
        id: 'sub-002',
        name: 'San Bernardino West Substation',
        type: 'SUBSTATION',
        status: 'WARNING',
        location: { longitude: -117.2898, latitude: 34.1083 },
        telemetry: { voltageKv: 112.4, loadPercent: 91, temperatureC: 84, recordedAt: RECORDED_AT },
    },
    {
        id: 'sub-003',
        name: 'Yucaipa East Substation',
        type: 'SUBSTATION',
        status: 'NORMAL',
        location: { longitude: -117.0431, latitude: 34.0336 },
        telemetry: { voltageKv: 69, loadPercent: 48, temperatureC: 52, recordedAt: RECORDED_AT },
    },
    {
        id: 'xfm-101',
        name: 'Loma Linda Transformer T1',
        type: 'TRANSFORMER',
        status: 'CRITICAL',
        location: { longitude: -117.2612, latitude: 34.0483 },
        telemetry: { voltageKv: 11.9, loadPercent: 108, temperatureC: 112, recordedAt: RECORDED_AT },
    },
    {
        id: 'xfm-102',
        name: 'Highland Transformer T4',
        type: 'TRANSFORMER',
        status: 'NORMAL',
        location: { longitude: -117.2086, latitude: 34.1283 },
        telemetry: { voltageKv: 12.47, loadPercent: 55, temperatureC: 61, recordedAt: RECORDED_AT },
    },
    {
        id: 'xfm-103',
        name: 'Mentone Transformer T2',
        type: 'TRANSFORMER',
        status: 'OFFLINE',
        location: { longitude: -117.134, latitude: 34.07 },
        telemetry: { voltageKv: 0, loadPercent: 0, temperatureC: 21, recordedAt: RECORDED_AT },
    },
    {
        id: 'fdr-201',
        name: 'Colton Feeder F7',
        type: 'FEEDER',
        status: 'WARNING',
        location: { longitude: -117.3137, latitude: 34.0739 },
        telemetry: { voltageKv: 12.1, loadPercent: 88, temperatureC: 47, recordedAt: RECORDED_AT },
    },
    {
        id: 'fdr-202',
        name: 'University Feeder F3',
        type: 'FEEDER',
        status: 'NORMAL',
        location: { longitude: -117.1636, latitude: 34.0631 },
        telemetry: { voltageKv: 12.47, loadPercent: 41, temperatureC: 39, recordedAt: RECORDED_AT },
    },
];

export const MOCK_ALERTS: readonly Alert[] = [
    {
        id: 'alt-5001',
        assetId: 'xfm-101',
        severity: 'CRITICAL',
        message: 'Oil temperature 112 C exceeds 105 C trip threshold',
        raisedAt: '2026-11-30T08:58:12Z',
        acknowledged: false,
    },
    {
        id: 'alt-5002',
        assetId: 'xfm-101',
        severity: 'CRITICAL',
        message: 'Load 108% exceeds 100% rated capacity',
        raisedAt: '2026-11-30T08:57:40Z',
        acknowledged: false,
    },
    {
        id: 'alt-5003',
        assetId: 'xfm-103',
        severity: 'CRITICAL',
        message: 'No telemetry received for 15 minutes',
        raisedAt: '2026-11-30T08:45:00Z',
        acknowledged: false,
    },
    {
        id: 'alt-5004',
        assetId: 'sub-002',
        severity: 'WARNING',
        message: 'Load 91% approaching rated capacity',
        raisedAt: '2026-11-30T08:52:30Z',
        acknowledged: false,
    },
    {
        id: 'alt-5005',
        assetId: 'fdr-201',
        severity: 'WARNING',
        message: 'Voltage 12.1 kV is 3% below nominal 12.47 kV',
        raisedAt: '2026-11-30T08:40:05Z',
        acknowledged: false,
    },
    {
        id: 'alt-4990',
        assetId: 'sub-001',
        severity: 'WARNING',
        message: 'Brief load spike to 87% (cleared)',
        raisedAt: '2026-11-30T06:12:00Z',
        acknowledged: true,
    },
];