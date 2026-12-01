import UniqueValueRenderer from '@arcgis/core/renderers/UniqueValueRenderer.js';
import SimpleMarkerSymbol from '@arcgis/core/symbols/SimpleMarkerSymbol.js';
import { ASSET_STATUSES, type AssetStatus } from '../../types/grid';

type MarkerShape = 'circle' | 'triangle' | 'diamond' | 'square';

interface StatusStyle {
  readonly label: string;
  readonly color: string;
  readonly shape: MarkerShape;
  readonly size: number;
}

/**
 * Visual encoding for each asset status.
 *
 * Color, shape AND size all change, so status stays readable for
 * color-blind users (WCAG 1.4.1 "Use of Color").
 *
 * Record<AssetStatus, ...> forces a style for every status: adding a new
 * status to ASSET_STATUSES is a compile error here until it gets a style.
 */
export const STATUS_STYLE: Record<AssetStatus, StatusStyle> = {
  NORMAL: { label: 'Normal', color: '#2e7d32', shape: 'circle', size: 10 },
  WARNING: { label: 'Warning', color: '#f59e0b', shape: 'triangle', size: 14 },
  CRITICAL: { label: 'Critical', color: '#dc2626', shape: 'diamond', size: 16 },
  OFFLINE: { label: 'Offline', color: '#6b7280', shape: 'square', size: 10 },
};

/** Renderer that styles each feature by its `status` attribute. */
export function createStatusRenderer(): UniqueValueRenderer {
  return new UniqueValueRenderer({
    field: 'status',
    legendOptions: { title: 'Asset status' },
    uniqueValueInfos: ASSET_STATUSES.map((status) => {
      const style = STATUS_STYLE[status];
      return {
        value: status,
        label: style.label,
        symbol: new SimpleMarkerSymbol({
          style: style.shape,
          color: style.color,
          size: style.size,
          outline: { color: 'white', width: 1.5 },
        }),
      };
    }),
  });
}