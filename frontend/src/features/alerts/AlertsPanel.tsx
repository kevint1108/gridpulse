import { useState } from 'react';
import { StatusSymbol } from '../map/StatusSymbol';
import { STATUS_STYLE } from '../map/statusStyle';
import { sortAlerts } from './sortAlerts';
import type { AlertsState } from './useAlerts';

/** Time only: alerts are recent, so the date adds noise. Uses the user's locale and time zone. */
const timeFormat = new Intl.DateTimeFormat(undefined, { timeStyle: 'medium' });

interface AlertsPanelProps {
  readonly state: AlertsState;
  /** Asset id -> display name, so each alert can say which asset it belongs to. */
  readonly assetNames: ReadonlyMap<string, string>;
  readonly selectedAssetId: string | null;
  readonly onSelectAsset: (assetId: string) => void;
  /** Acknowledges an alert; resolves when the API has applied it. */
  readonly onAcknowledge: (alertId: string) => Promise<void>;
}

export function AlertsPanel({ state, assetNames, selectedAssetId, onSelectAsset, onAcknowledge }: AlertsPanelProps) {
  const [acknowledging, setAcknowledging] = useState<string | null>(null);
  const [ackError, setAckError] = useState<string | null>(null);

  async function acknowledge(alertId: string) {
    setAcknowledging(alertId);
    setAckError(null);
    try {
      await onAcknowledge(alertId);
    } catch (error: unknown) {
      setAckError(error instanceof Error ? error.message : String(error));
    } finally {
      setAcknowledging(null);
    }
  }

  return (
    <section className="alerts-panel" aria-labelledby="alerts-panel-title">
      <h2 id="alerts-panel-title" className="alerts-panel__title">
        Active alerts
        {state.status === 'success' && (
          <span className="alerts-panel__count">{state.data.length}</span>
        )}
      </h2>

      {state.status === 'loading' && <p className="alerts-panel__message">Loading alerts…</p>}

      {state.status === 'error' && (
        <p className="alerts-panel__message alerts-panel__message--error" role="alert">
          Could not load alerts: {state.error.message}
        </p>
      )}

      {state.status === 'success' && state.refreshError && (
        <p className="alerts-panel__message alerts-panel__message--warning" role="status">
          Connection lost, showing the last known alerts. Retrying…
        </p>
      )}

      {ackError && (
        <p className="alerts-panel__message alerts-panel__message--error" role="alert">
          Could not acknowledge: {ackError}
        </p>
      )}

      {state.status === 'success' && state.data.length === 0 && (
        <p className="alerts-panel__message">No active alerts. All systems normal.</p>
      )}

      {state.status === 'success' && state.data.length > 0 && (
        <ul className="alerts-panel__list">
          {sortAlerts(state.data).map((alert) => {
            const assetName = assetNames.get(alert.assetId) ?? alert.assetId;
            return (
              <li key={alert.id} className="alerts-panel__row">
                <button
                  type="button"
                  className="alert-item"
                  aria-current={alert.assetId === selectedAssetId ? 'true' : undefined}
                  onClick={() => onSelectAsset(alert.assetId)}
                >
                  <span className="alert-item__severity">
                    <StatusSymbol status={alert.severity} /> {STATUS_STYLE[alert.severity].label}
                  </span>
                  <span className="alert-item__asset">{assetName}</span>
                  <span className="alert-item__message">{alert.message}</span>
                  <time className="alert-item__time" dateTime={alert.raisedAt}>
                    {timeFormat.format(new Date(alert.raisedAt))}
                  </time>
                </button>
                {/* A sibling, not nested: a button inside a button is invalid HTML. */}
                <button
                  type="button"
                  className="alert-item__ack"
                  disabled={acknowledging !== null}
                  aria-label={`Acknowledge ${STATUS_STYLE[alert.severity].label} alert for ${assetName}`}
                  onClick={() => void acknowledge(alert.id)}
                >
                  {acknowledging === alert.id ? 'Acknowledging…' : 'Acknowledge'}
                </button>
              </li>
            );
          })}
        </ul>
      )}
    </section>
  );
}
