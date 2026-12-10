import {
  ALERT_SEVERITIES,
  ASSET_STATUSES,
  ASSET_TYPES,
  type Alert,
  type Asset,
  type GeoPoint,
  type Telemetry,
} from '../../types/grid';

/**
 * Runtime validation at the API boundary ("parse, don't validate").
 *
 * TypeScript types disappear at runtime: `await response.json()` is really `unknown`.
 * These functions check every field and build a fresh, correctly typed object,
 * so malformed data fails here with a precise message instead of crashing a component later.
 * Unknown extra fields are dropped.
 */

/** Thrown when the API returns data that does not match the expected shape. */
export class InvalidResponseError extends Error {
  readonly path: string;

  constructor(path: string, expected: string) {
    super(`Invalid API response at ${path}: expected ${expected}`);
    this.name = 'InvalidResponseError';
    this.path = path;
  }
}

type JsonObject = Readonly<Record<string, unknown>>;

function object(value: unknown, path: string): JsonObject {
  if (typeof value !== 'object' || value === null || Array.isArray(value)) {
    throw new InvalidResponseError(path, 'an object');
  }
  return value as JsonObject;
}

function array(value: unknown, path: string): readonly unknown[] {
  if (!Array.isArray(value)) throw new InvalidResponseError(path, 'an array');
  return value;
}

function string(obj: JsonObject, key: string, path: string): string {
  const value = obj[key];
  if (typeof value !== 'string' || value === '') {
    throw new InvalidResponseError(`${path}.${key}`, 'a non-empty string');
  }
  return value;
}

function number(obj: JsonObject, key: string, path: string): number {
  const value = obj[key];
  if (typeof value !== 'number' || !Number.isFinite(value)) {
    throw new InvalidResponseError(`${path}.${key}`, 'a finite number');
  }
  return value;
}

function boolean(obj: JsonObject, key: string, path: string): boolean {
  const value = obj[key];
  if (typeof value !== 'boolean') throw new InvalidResponseError(`${path}.${key}`, 'a boolean');
  return value;
}

function oneOf<T extends string>(allowed: readonly T[], obj: JsonObject, key: string, path: string): T {
  const value = obj[key];
  if (typeof value !== 'string' || !(allowed as readonly string[]).includes(value)) {
    throw new InvalidResponseError(`${path}.${key}`, `one of ${allowed.join(', ')}`);
  }
  return value as T;
}

function timestamp(obj: JsonObject, key: string, path: string): string {
  const value = string(obj, key, path);
  if (Number.isNaN(Date.parse(value))) {
    throw new InvalidResponseError(`${path}.${key}`, 'an ISO 8601 timestamp');
  }
  return value;
}

function parseGeoPoint(value: unknown, path: string): GeoPoint {
  const obj = object(value, path);
  return {
    longitude: number(obj, 'longitude', path),
    latitude: number(obj, 'latitude', path),
  };
}

function parseTelemetry(value: unknown, path: string): Telemetry {
  const obj = object(value, path);
  return {
    voltageKv: number(obj, 'voltageKv', path),
    loadPercent: number(obj, 'loadPercent', path),
    temperatureC: number(obj, 'temperatureC', path),
    recordedAt: timestamp(obj, 'recordedAt', path),
  };
}

export function parseAsset(value: unknown, path = 'asset'): Asset {
  const obj = object(value, path);
  return {
    id: string(obj, 'id', path),
    name: string(obj, 'name', path),
    type: oneOf(ASSET_TYPES, obj, 'type', path),
    status: oneOf(ASSET_STATUSES, obj, 'status', path),
    location: parseGeoPoint(obj.location, `${path}.location`),
    telemetry: parseTelemetry(obj.telemetry, `${path}.telemetry`),
  };
}

export function parseAlert(value: unknown, path = 'alert'): Alert {
  const obj = object(value, path);
  return {
    id: string(obj, 'id', path),
    assetId: string(obj, 'assetId', path),
    severity: oneOf(ALERT_SEVERITIES, obj, 'severity', path),
    message: string(obj, 'message', path),
    raisedAt: timestamp(obj, 'raisedAt', path),
    acknowledged: boolean(obj, 'acknowledged', path),
  };
}

export function parseAssets(value: unknown): readonly Asset[] {
  return array(value, 'assets').map((item, index) => parseAsset(item, `assets[${index}]`));
}

export function parseAlerts(value: unknown): readonly Alert[] {
  return array(value, 'alerts').map((item, index) => parseAlert(item, `alerts[${index}]`));
}
