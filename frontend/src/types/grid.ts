/**
 * Domain model for the GridPulse control system
 * 
 * Pure TypeScript: no React and no ArcGIS imports.
 * Every other layer (mock service, map panels, and the Spring Boot API
 * client in Sprint 2) depens on these types, never the other way around.
 */

//------------------------------------------------------------------------------
//Enumerations (as const arrays + derived union types instead of `enum)
//------------------------------------------------------------------------------

/** All operational statuses, ordered from healthiest to least available. */
export const ASSET_STATUSES = ['NORMAL', 'WARNING', 'CRITICAL', 'OFFLINE'] as const;
export type AssetStatus = (typeof ASSET_STATUSES)[number];

export const ASSET_TYPES = ['SUBSTATION', 'TRANSFORMER', 'FEEDER'] as const;
export type AssetType = (typeof ASSET_TYPES)[number];

/** Only abnormal states raise alerts, so severity is a subset of status. */
export const ALERT_SEVERITIES = ['WARNING', 'CRITICAL'] as const;
export type AlertSeverity = (typeof ALERT_SEVERITIES)[number];

/** Operator commands accepted by POST /api/v1/assets/{id}/commands (US-8). */
export const COMMAND_TYPES = ['OPEN_BREAKER', 'CLOSE_BREAKER', 'RESET'] as const;
export type CommandType = (typeof COMMAND_TYPES)[number];

//------------------------------------------------------------------------------
//Value types
//------------------------------------------------------------------------------

/** ISO 8601 UTC timestamp, e.g. "2026-11-30T09:15:00Z". JSON has no Date type. */
export type IsoTimestamp = string;

/** WGS84 coordinates in decimal degrees. */
export interface GeoPoint {
  /** x axis, -180..180 */
  readonly longitude: number;
  /** y axis, -90..90 */
  readonly latitude: number;
}

/** Latest sensor reading for an asset. Units are part of the field names. */
export interface Telemetry {
  readonly voltageKv: number;
  readonly loadPercent: number;
  readonly temperatureC: number;
  readonly recordedAt: IsoTimestamp;
}

// ---------------------------------------------------------------------------
// Entities
// ---------------------------------------------------------------------------

export interface Asset {
  readonly id: string;
  readonly name: string;
  readonly type: AssetType;
  readonly status: AssetStatus;
  readonly location: GeoPoint;
  readonly telemetry: Telemetry;
}

export interface Alert {
  readonly id: string;
  /** References Asset.id; using the indexed type keeps the two in sync. */
  readonly assetId: Asset['id'];
  readonly severity: AlertSeverity;
  readonly message: string;
  readonly raisedAt: IsoTimestamp;
  readonly acknowledged: boolean;
}
