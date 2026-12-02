import type { AssetStatus } from '../../types/grid';
import { STATUS_STYLE } from './statusStyle';

/** Derived from STATUS_STYLE, so the glyph can never drift from the map symbol. */
type MarkerShape = (typeof STATUS_STYLE)[AssetStatus]['shape'];

const SHAPE_GLYPH: Record<MarkerShape, string> = {
  circle: '●',
  triangle: '▲',
  diamond: '◆',
  square: '■',
};

interface StatusSymbolProps {
  readonly status: AssetStatus;
}

/**
 * Colored glyph that matches the map symbol for a status.
 * Decorative only (hidden from screen readers): always pair it with a text label.
 */
export function StatusSymbol({ status }: StatusSymbolProps) {
  const style = STATUS_STYLE[status];
  return (
    <span aria-hidden="true" style={{ color: style.color }}>
      {SHAPE_GLYPH[style.shape]}
    </span>
  );
}