import { useCallback, useMemo, useState } from 'react';
import { AlertsPanel } from './features/alerts/AlertsPanel';
import { useAlerts } from './features/alerts/useAlerts';
import { AssetDetailPanel } from './features/assets/AssetDetailPanel';
import { useAssets } from './features/assets/useAssets';
import { GridMap } from './features/map/GridMap';
import type { Asset } from './types/grid';

/** Stable reference: a new [] on every render would re-run GridMap's effects. */
const NO_ASSETS: readonly Asset[] = [];

export default function App() {
  const assetsState = useAssets();
  const alertsState = useAlerts();
  const assets = assetsState.status === 'success' ? assetsState.assets : NO_ASSETS;

  // Lifted state: shared by the map (highlight + focus), the detail panel and the alerts list.
  // Store the id, not the object, so every view always shows the latest data.
  const [selectedAssetId, setSelectedAssetId] = useState<string | null>(null);
  const selectedAsset = assets.find((asset) => asset.id === selectedAssetId);

  // Stable function identity, so the panel's Escape-key effect does not re-subscribe on every render.
  const clearSelection = useCallback(() => setSelectedAssetId(null), []);

  // Asset id -> name lookup for the alerts list. Rebuilt only when the assets change.
  const assetNames = useMemo(
    () => new Map(assets.map((asset) => [asset.id, asset.name] as const)),
    [assets],
  );

  return (
    <div className="app">
      <div className="sidebar">
        <h1 className="app-title">GridPulse</h1>
        <AlertsPanel
          state={alertsState}
          assetNames={assetNames}
          selectedAssetId={selectedAssetId}
          onSelectAsset={setSelectedAssetId}
        />
      </div>

      <main className="map-area">
        <GridMap
          assets={assets}
          selectedAssetId={selectedAssetId}
          onSelectAsset={setSelectedAssetId}
        />

        {selectedAsset && <AssetDetailPanel asset={selectedAsset} onClose={clearSelection} />}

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
      </main>
    </div>
  );
}