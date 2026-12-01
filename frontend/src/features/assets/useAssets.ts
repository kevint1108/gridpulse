import { useEffect, useState } from 'react';
import { telemetryService } from '../../services';
import type { Asset } from '../../types/grid';

/** Discriminated union: each status carries exactly the data that makes sense for it. */
export type AssetsState =
  | { readonly status: 'loading' }
  | { readonly status: 'error'; readonly error: Error }
  | { readonly status: 'success'; readonly assets: readonly Asset[] };

export function useAssets(): AssetsState {
  const [state, setState] = useState<AssetsState>({ status: 'loading' });

  useEffect(() => {
    // Ignore results that arrive after unmount (also covers StrictMode's double-run in dev).
    let cancelled = false;

    telemetryService
      .getAssets()
      .then((assets) => {
        if (!cancelled) setState({ status: 'success', assets });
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