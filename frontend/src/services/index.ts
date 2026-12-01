import { createMockTelemetryService } from './mock/mockTelemetry';
import type { TelemetryService } from './telemetryService';

/**
 * Composition root for data access.
 * This is the only line that changes in Sprint 2 (mock -> HTTP client)
 */
export const telemetryService: TelemetryService = createMockTelemetryService();