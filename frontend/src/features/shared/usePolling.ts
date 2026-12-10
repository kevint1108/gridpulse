import { useCallback, useEffect, useState } from 'react';

/** How often the dashboard asks the API for fresh data. The simulator ticks every 3 s. */
export const POLL_INTERVAL_MS = 3000;

/**
 * One status at a time. Once data has loaded, a failed refresh keeps showing the last good data
 * and reports `refreshError`, so a brief backend hiccup doesn't blank the map.
 */
export type PollingState<T> =
  | { readonly status: 'loading' }
  | { readonly status: 'error'; readonly error: Error }
  | { readonly status: 'success'; readonly data: T; readonly refreshError?: Error };

export interface Polling<T> {
  readonly state: PollingState<T>;
  /** Loads again right away (e.g. after a command), then continues on the normal schedule. */
  readonly refresh: () => void;
}

const toError = (error: unknown): Error => (error instanceof Error ? error : new Error(String(error)));

/**
 * Calls `load` now and then every `intervalMs` until the component unmounts.
 *
 * - Chained setTimeout, not setInterval: the next request starts only after the previous one
 *   finished, so slow responses never pile up.
 * - Unmount (or StrictMode's dev double-run) aborts the in-flight request and stops the timer.
 * - `load` must be stable (defined outside the component or wrapped in useCallback).
 */
export function usePolling<T>(
  load: (signal: AbortSignal) => Promise<T>,
  intervalMs: number = POLL_INTERVAL_MS,
): Polling<T> {
  const [state, setState] = useState<PollingState<T>>({ status: 'loading' });
  const [refreshCount, setRefreshCount] = useState(0);
  const refresh = useCallback(() => setRefreshCount((count) => count + 1), []);

  useEffect(() => {
    const controller = new AbortController();
    let timer: ReturnType<typeof setTimeout> | undefined;

    async function poll() {
      try {
        const data = await load(controller.signal);
        if (!controller.signal.aborted) setState({ status: 'success', data });
      } catch (error: unknown) {
        if (controller.signal.aborted) return; // we cancelled it: not a real failure
        const failure = toError(error);
        setState((previous) =>
          previous.status === 'success'
            ? { status: 'success', data: previous.data, refreshError: failure }
            : { status: 'error', error: failure },
        );
      }
      if (!controller.signal.aborted) timer = setTimeout(poll, intervalMs);
    }

    void poll();

    return () => {
      controller.abort();
      clearTimeout(timer);
    };
  }, [load, intervalMs, refreshCount]);

  return { state, refresh };
}
