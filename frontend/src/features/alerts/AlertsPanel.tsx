import { StatusSymbol } from '../map/StatusSymbol';
import { STATUS_STYLE } from '../map/statusStyle';
import { sortAlerts } from './sortAlerts';
import type { AlertsState } from './useAlerts';

/** Time only: alerts are recent, so the date adds noise. Uses the user's locale and time zone. */
const timeFormat = new Intl.DateTimeFormat(undefined, { timeStyle: 'short' });

interface AlertsPanelProps {
  readonly state: AlertsState;
  /** Asset id -> display name, so each alert can say which asset it belongs to. */
  readonly assetNames: ReadonlyMap<string, string>;
  readonly selectedAssetId: string | null;
  readonly onSelectAsset: (assetId: string) => void;
}

export function AlertsPanel({ state, assetNames, selectedAssetId, onSelectAsset }: AlertsPanelProps) {
  return (
    <section className="alerts-panel" aria-labelledby="alerts-panel-title">
      <h2 id="alerts-panel-title" className="alerts-panel__title">
        Active alerts
        {state.status === 'success' && (
          <span className="alerts-panel__count">{state.alerts.length}</span>
        )}
      </h2>

      {state.status === 'loading' && <p className="alerts-panel__message">Loading alerts…</p>}

      {state.status === 'error' && (
        <p className="alerts-panel__message alerts-panel__message--error" role="alert">
          Could not load alerts: {state.error.message}
        </p>
      )}

      {state.status === 'success' && state.alerts.length === 0 && (
        <p className="alerts-panel__message">No active alerts. All systems normal.</p>
      )}

      {state.status === 'success' && state.alerts.length > 0 && (
        <ul className="alerts-panel__list">
          {sortAlerts(state.alerts).map((alert) => (
            <li key={alert.id}>
              <button
                type="button"
                className="alert-item"
                aria-current={alert.assetId === selectedAssetId ? 'true' : undefined}
                onClick={() => onSelectAsset(alert.assetId)}
              >
                <span className="alert-item__severity">
                  <StatusSymbol status={alert.severity} /> {STATUS_STYLE[alert.severity].label}
                </span>
                <span className="alert-item__asset">
                  {assetNames.get(alert.assetId) ?? alert.assetId}
                </span>
                <span className="alert-item__message">{alert.message}</span>
                <time className="alert-item__time" dateTime={alert.raisedAt}>
                  {timeFormat.format(new Date(alert.raisedAt))}
                </time>
              </button>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}