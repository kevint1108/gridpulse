import { telemetryService } from '../../services';
import type { Alert } from '../../types/grid';
import { usePolling, type Polling, type PollingState } from '../shared/usePolling';

export type AlertsState = PollingState<readonly Alert[]>;

/** Defined once, outside the component: a stable function, so polling doesn't restart on every render. */
const loadAlerts = (signal: AbortSignal) => telemetryService.getActiveAlerts(signal);

/** Live list of active (unacknowledged) alerts, refreshed every few seconds. */
export function useAlerts(): Polling<readonly Alert[]> {
  return usePolling(loadAlerts);
}
