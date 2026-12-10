import { describe, expect, it } from 'vitest';
import { InvalidResponseError, parseAlerts, parseAssets } from './parse';

/** A valid asset exactly as the Spring Boot API returns it. */
function apiAsset(overrides: Record<string, unknown> = {}) {
  return {
    id: 'xfm-101',
    name: 'Loma Linda Transformer T1',
    type: 'TRANSFORMER',
    status: 'CRITICAL',
    location: { longitude: -117.2612, latitude: 34.0483 },
    telemetry: { voltageKv: 11.9, loadPercent: 108, temperatureC: 112, recordedAt: '2026-12-09T20:00:00.123Z' },
    ...overrides,
  };
}

function apiAlert(overrides: Record<string, unknown> = {}) {
  return {
    id: 'alt-1',
    assetId: 'xfm-101',
    severity: 'CRITICAL',
    message: 'Load 108.0% exceeds 100% rated capacity',
    raisedAt: '2026-12-09T20:00:00Z',
    acknowledged: false,
    ...overrides,
  };
}

describe('parseAssets', () => {
  it('accepts a valid response and keeps every field', () => {
    expect(parseAssets([apiAsset()])).toEqual([apiAsset()]);
  });

  it('drops unknown extra fields', () => {
    const [asset] = parseAssets([apiAsset({ internalNote: 'secret' })]);
    expect(asset).not.toHaveProperty('internalNote');
  });

  it('rejects a response that is not an array', () => {
    expect(() => parseAssets({ assets: [] })).toThrow(InvalidResponseError);
  });

  it('reports the exact path of a missing nested field', () => {
    const broken = apiAsset({ telemetry: { voltageKv: 11.9, loadPercent: 108, recordedAt: '2026-12-09T20:00:00Z' } });
    expect(() => parseAssets([apiAsset(), broken])).toThrow('assets[1].telemetry.temperatureC');
  });

  it('rejects an unknown status value', () => {
    expect(() => parseAssets([apiAsset({ status: 'EXPLODED' })])).toThrow(
      'assets[0].status: expected one of NORMAL, WARNING, CRITICAL, OFFLINE',
    );
  });

  it('rejects numbers sent as strings and non-finite numbers', () => {
    const asString = apiAsset({ location: { longitude: '-117.26', latitude: 34.05 } });
    expect(() => parseAssets([asString])).toThrow('assets[0].location.longitude');

    const notFinite = apiAsset({ location: { longitude: Number.NaN, latitude: 34.05 } });
    expect(() => parseAssets([notFinite])).toThrow('a finite number');
  });

  it('rejects a timestamp that is not a date', () => {
    const broken = apiAsset({ telemetry: { ...apiAsset().telemetry, recordedAt: 'yesterday' } });
    expect(() => parseAssets([broken])).toThrow('an ISO 8601 timestamp');
  });

  it('rejects null instead of an object', () => {
    expect(() => parseAssets([null])).toThrow('assets[0]: expected an object');
  });
});

describe('parseAlerts', () => {
  it('accepts a valid response', () => {
    expect(parseAlerts([apiAlert()])).toEqual([apiAlert()]);
  });

  it('rejects OFFLINE as an alert severity (only WARNING or CRITICAL)', () => {
    expect(() => parseAlerts([apiAlert({ severity: 'OFFLINE' })])).toThrow('alerts[0].severity');
  });

  it('rejects a missing acknowledged flag', () => {
    const withoutFlag: Record<string, unknown> = apiAlert();
    delete withoutFlag.acknowledged;
    expect(() => parseAlerts([withoutFlag])).toThrow('alerts[0].acknowledged: expected a boolean');
  });
});
