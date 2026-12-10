import { useEffect, useState } from 'react';
import type { Asset, AssetType, CommandType } from '../../types/grid';
import { StatusSymbol } from '../map/StatusSymbol';
import { STATUS_STYLE } from '../map/statusStyle';

const ASSET_TYPE_LABEL: Record<AssetType, string> = {
  SUBSTATION: 'Substation',
  TRANSFORMER: 'Transformer',
  FEEDER: 'Feeder',
};

const COMMAND_LABEL: Record<CommandType, string> = {
  OPEN_BREAKER: 'Open breaker',
  CLOSE_BREAKER: 'Close breaker',
  RESET: 'Reset',
};

const COMMAND_HINT: Record<CommandType, string> = {
  OPEN_BREAKER: 'De-energize this asset until the breaker is closed again',
  CLOSE_BREAKER: 'Re-energize an asset whose breaker was opened by an operator',
  RESET: 'Field crew fixed it: close the breaker and return to normal operation',
};

/** Formats in the user's own locale and time zone. */
const timeFormat = new Intl.DateTimeFormat(undefined, {
  dateStyle: 'medium',
  timeStyle: 'medium',
});

interface AssetDetailPanelProps {
  readonly asset: Asset;
  readonly onClose: () => void;
  /** Sends a command to the asset; resolves when the API has applied it. */
  readonly onCommand: (assetId: string, command: CommandType) => Promise<void>;
}

export function AssetDetailPanel({ asset, onClose, onCommand }: AssetDetailPanelProps) {
  // Which command is in flight (buttons are disabled meanwhile), and the last failure.
  const [pending, setPending] = useState<CommandType | null>(null);
  const [commandError, setCommandError] = useState<string | null>(null);

  // Keyboard users can dismiss the panel with Escape.
  useEffect(() => {
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [onClose]);

  const { telemetry } = asset;
  const energized = telemetry.voltageKv > 0;
  // Offer the breaker action that makes sense now, plus Reset.
  const commands: readonly CommandType[] = energized ? ['OPEN_BREAKER', 'RESET'] : ['CLOSE_BREAKER', 'RESET'];

  async function send(command: CommandType) {
    setPending(command);
    setCommandError(null);
    try {
      await onCommand(asset.id, command);
    } catch (error: unknown) {
      setCommandError(error instanceof Error ? error.message : String(error));
    } finally {
      setPending(null);
    }
  }

  return (
    <aside className="detail-panel" aria-labelledby="detail-panel-title">
      <header className="detail-panel__header">
        <h2 id="detail-panel-title">{asset.name}</h2>
        <button
          type="button"
          className="detail-panel__close"
          onClick={onClose}
          aria-label="Close asset details"
        >
          ✕
        </button>
      </header>

      <p className="detail-panel__meta">
        {ASSET_TYPE_LABEL[asset.type]} · <StatusSymbol status={asset.status} />{' '}
        {STATUS_STYLE[asset.status].label}
      </p>

      <dl className="detail-panel__readings">
        <dt>Voltage</dt>
        <dd>{telemetry.voltageKv} kV</dd>

        <dt>Load</dt>
        <dd>{telemetry.loadPercent} %</dd>

        <dt>Temperature</dt>
        <dd>{telemetry.temperatureC} °C</dd>

        <dt>Last updated</dt>
        <dd>
          <time dateTime={telemetry.recordedAt}>
            {timeFormat.format(new Date(telemetry.recordedAt))}
          </time>
        </dd>
      </dl>

      <div className="detail-panel__commands" role="group" aria-label="Asset commands">
        {commands.map((command) => (
          <button
            key={command}
            type="button"
            className={`command-button${command === 'OPEN_BREAKER' ? ' command-button--danger' : ''}`}
            title={COMMAND_HINT[command]}
            disabled={pending !== null}
            aria-busy={pending === command}
            onClick={() => void send(command)}
          >
            {pending === command ? 'Sending…' : COMMAND_LABEL[command]}
          </button>
        ))}
      </div>

      {commandError && (
        <p className="detail-panel__error" role="alert">
          Command failed: {commandError}
        </p>
      )}
    </aside>
  );
}
