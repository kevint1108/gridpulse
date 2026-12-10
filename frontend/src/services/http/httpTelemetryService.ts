import type { CommandType } from '../../types/grid';
import type { TelemetryService } from '../telemetryService';
import { parseAlert, parseAlerts, parseAsset, parseAssets } from './parse';

/** A non-2xx response from the API, with the human-readable reason from its problem-detail body. */
export class ApiError extends Error {
  readonly status: number;

  constructor(status: number, message: string) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
  }
}

interface HttpTelemetryOptions {
  /**
   * Relative by default: in development Vite proxies /api to Spring Boot,
   * and in production CloudFront routes /api to the backend (Sprint 3). No CORS either way.
   */
  readonly baseUrl?: string;
  /** Injectable for tests. Defaults to the browser's fetch. */
  readonly fetchFn?: typeof fetch;
}

/** Reads the RFC 9457 problem-detail body the API returns on errors, if there is one. */
async function errorMessage(response: Response): Promise<string> {
  try {
    const body: unknown = await response.json();
    if (typeof body === 'object' && body !== null) {
      const { detail, title } = body as { detail?: unknown; title?: unknown };
      if (typeof detail === 'string' && detail !== '') return detail;
      if (typeof title === 'string' && title !== '') return title;
    }
  } catch {
    // Not JSON (e.g. the proxy's own error page): fall through to the status text.
  }
  return `Request failed with status ${response.status}${response.statusText ? ` ${response.statusText}` : ''}`;
}

export function createHttpTelemetryService({
  baseUrl = '/api/v1',
  fetchFn = (input, init) => fetch(input, init),
}: HttpTelemetryOptions = {}): TelemetryService {
  async function request(path: string, init?: RequestInit): Promise<unknown> {
    const response = await fetchFn(`${baseUrl}${path}`, {
      ...init,
      headers: { Accept: 'application/json', ...init?.headers },
    });
    if (!response.ok) throw new ApiError(response.status, await errorMessage(response));
    return response.json();
  }

  return {
    async getAssets(signal) {
      return parseAssets(await request('/assets', { signal }));
    },

    async getActiveAlerts(signal) {
      return parseAlerts(await request('/alerts', { signal }));
    },

    async sendCommand(assetId: string, command: CommandType) {
      const body = await request(`/assets/${encodeURIComponent(assetId)}/commands`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ type: command }),
      });
      return parseAsset(body);
    },

    async acknowledgeAlert(alertId: string) {
      const body = await request(`/alerts/${encodeURIComponent(alertId)}/ack`, { method: 'POST' });
      return parseAlert(body);
    },
  };
}
