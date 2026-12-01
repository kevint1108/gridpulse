import { useAssets } from './features/assets/useAssets';
import { GridMap } from './features/map/GridMap';
import type { Asset } from './types/grid';

/** Stable reference: a new [] on every render would re-run GridMap's effect. */
const NO_ASSETS: readonly Asset[] = [];

export default function App() {
  const assetsState = useAssets();
  const assets = assetsState.status === 'success' ? assetsState.assets : NO_ASSETS;

  return (
    <div className="app">
      <GridMap assets={assets} />

      {assetsState.status === 'loading' && (
        <div className="map-status" role="status">
          Loading grid assets…
        </div>
      )}

      {assetsState.status === 'error' && (
        <div className="map-status map-status--error" role="alert">
          Could not load grid assets: {assetsState.error.message}
        </div>
      )}
    </div>
  );
}