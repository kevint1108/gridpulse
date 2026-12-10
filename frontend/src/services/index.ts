import { createHttpTelemetryService } from './http/httpTelemetryService';
import type { TelemetryService } from './telemetryService';

/**
 * Composition root for data access: the only line that changes to switch data sources.
 * Live Spring Boot API (US-9). For offline demos, use createMockTelemetryService() from './mock/mockTelemetry'.
 */
export const telemetryService: TelemetryService = createHttpTelemetryService();
