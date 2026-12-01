import { useEffect } from 'react';
import type { Asset, AssetStatus, AssetType } from '../../types/grid';
import { STATUS_STYLE } from '../map/statusStyle';

const ASSET_TYPE_LABEL: Record<AssetType, string> = {
  SUBSTATION: 'Substation',
  TRANSFORMER: 'Transformer',
  FEEDER: 'Feeder',
};

/** Derived from STATUS_STYLE, so the panel can never drift from the map symbols. */
type MarkerShape = (typeof STATUS_STYLE)[AssetStatus]['shape'];

const SHAPE_GLYPH: Record<MarkerShape, string> = {
  circle: '●',
  triangle: '▲',
  diamond: '◆',
  square: '■',
};

/** Formats in the user's own locale and time zone. */
const timeFormat = new Intl.DateTimeFormat(undefined, {
  dateStyle: 'medium',
  timeStyle: 'short',
});

interface AssetDetailPanelProps {
  readonly asset: Asset;
  readonly onClose: () => void;
}

export function AssetDetailPanel({ asset, onClose }: AssetDetailPanelProps) {
  // Keyboard users can dismiss the panel with Escape.
  useEffect(() => {
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [onClose]);

  const style = STATUS_STYLE[asset.status];
  const { telemetry } = asset;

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
        {ASSET_TYPE_LABEL[asset.type]} ·{' '}
        <span aria-hidden="true" style={{ color: style.color }}>
          {SHAPE_GLYPH[style.shape]}
        </span>{' '}
        {style.label}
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
    </aside>
  );
}