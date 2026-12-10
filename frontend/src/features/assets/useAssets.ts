import { telemetryService } from '../../services';
import type { Asset } from '../../types/grid';
import { usePolling, type Polling, type PollingState } from '../shared/usePolling';

export type AssetsState = PollingState<readonly Asset[]>;

/** Defined once, outside the component: a stable function, so polling doesn't restart on every render. */
const loadAssets = (signal: AbortSignal) => telemetryService.getAssets(signal);

/** Live list of grid assets, refreshed every few seconds. */
export function useAssets(): Polling<readonly Asset[]> {
  return usePolling(loadAssets);
}
