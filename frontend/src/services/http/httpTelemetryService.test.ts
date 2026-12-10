import { describe, expect, it, vi } from 'vitest';
import { ApiError, createHttpTelemetryService } from './httpTelemetryService';
import { InvalidResponseError } from './parse';

function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': status >= 400 ? 'application/problem+json' : 'application/json' },
  });
}

const asset = {
  id: 'sub-001',
  name: 'Redlands Central Substation',
  type: 'SUBSTATION',
  status: 'OFFLINE',
  location: { longitude: -117.1825, latitude: 34.0556 },
  telemetry: { voltageKv: 0, loadPercent: 0, temperatureC: 58, recordedAt: '2026-12-09T20:00:00Z' },
};

describe('createHttpTelemetryService', () => {
  it('posts a command as JSON to the asset command endpoint', async () => {
    const fetchFn = vi.fn<typeof fetch>().mockResolvedValue(jsonResponse(asset));
    const service = createHttpTelemetryService({ fetchFn });

    const updated = await service.sendCommand('sub-001', 'OPEN_BREAKER');

    expect(updated.status).toBe('OFFLINE');
    const [url, init] = fetchFn.mock.calls[0];
    expect(url).toBe('/api/v1/assets/sub-001/commands');
    expect(init?.method).toBe('POST');
    expect(init?.body).toBe('{"type":"OPEN_BREAKER"}');
  });

  it('turns a problem-detail error into an ApiError with the API message', async () => {
    const problem = { title: 'Asset not found', status: 404, detail: "No asset with id 'nope'" };
    const fetchFn = vi.fn<typeof fetch>().mockResolvedValue(jsonResponse(problem, 404));
    const service = createHttpTelemetryService({ fetchFn });

    const result = service.sendCommand('nope', 'RESET');

    await expect(result).rejects.toBeInstanceOf(ApiError);
    await expect(result).rejects.toThrow("No asset with id 'nope'");
  });

  it('rejects malformed data instead of passing it to the UI', async () => {
    const fetchFn = vi.fn<typeof fetch>().mockResolvedValue(jsonResponse([{ ...asset, status: 'BROKEN' }]));
    const service = createHttpTelemetryService({ fetchFn });

    await expect(service.getAssets()).rejects.toBeInstanceOf(InvalidResponseError);
  });
});
