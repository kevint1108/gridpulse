import { useEffect, useState } from 'react';
import { telemetryService } from '../../services';
import type { Alert } from '../../types/grid';

/** Same discriminated-union pattern as AssetState: one status at a time. */
export type AlertsState =
    | { readonly status: 'loading' }
    | { readonly status: 'error'; readonly error: Error }
    | { readonly status: 'success'; readonly alerts: readonly Alert[] };

export function useAlerts(): AlertsState {
  const [state, setState] = useState<AlertsState>({ status: 'loading' });

  useEffect(() => {
    // Ignore results that arrive after unmount (also covers StrictMode's double-run in dev).
    let cancelled = false;

    telemetryService
      .getActiveAlerts()
      .then((alerts) => {
        if (!cancelled) setState({ status: 'success', alerts });
      })
      .catch((error: unknown) => {
        if (!cancelled) {
          setState({
            status: 'error',
            error: error instanceof Error ? error : new Error(String(error)),
          });
        }
      });

    return () => {
      cancelled = true;
    };
  }, []);

  return state;
}