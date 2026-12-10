import { useCallback, useMemo, useState } from 'react';
import { AlertsPanel } from './features/alerts/AlertsPanel';
import { useAlerts } from './features/alerts/useAlerts';
import { AssetDetailPanel } from './features/assets/AssetDetailPanel';
import { useAssets } from './features/assets/useAssets';
import { GridMap } from './features/map/GridMap';
import { telemetryService } from './services';
import type { Asset, CommandType } from './types/grid';

/** Stable reference: a new [] on every render would re-run GridMap's effects. */
const NO_ASSETS: readonly Asset[] = [];

export default function App() {
  const { state: assetsState, refresh: refreshAssets } = useAssets();
  const { state: alertsState, refresh: refreshAlerts } = useAlerts();
  const assets = assetsState.status === 'success' ? assetsState.data : NO_ASSETS;

  // Lifted state: shared by the map (highlight + focus), the detail panel and the alerts list.
  // Store the id, not the object, so every view always shows the latest polled data.
  const [selectedAssetId, setSelectedAssetId] = useState<string | null>(null);
  const selectedAsset = assets.find((asset) => asset.id === selectedAssetId);

  // Stable function identity, so the panel's Escape-key effect does not re-subscribe on every render.
  const clearSelection = useCallback(() => setSelectedAssetId(null), []);

  // After a write, refresh both lists right away instead of waiting for the next poll.
  const sendCommand = useCallback(
    async (assetId: string, command: CommandType) => {
      await telemetryService.sendCommand(assetId, command);
      refreshAssets();
      refreshAlerts();
    },
    [refreshAssets, refreshAlerts],
  );

  const acknowledgeAlert = useCallback(
    async (alertId: string) => {
      await telemetryService.acknowledgeAlert(alertId);
      refreshAlerts();
    },
    [refreshAlerts],
  );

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
          onAcknowledge={acknowledgeAlert}
        />
      </div>

      <main className="map-area">
        <GridMap
          assets={assets}
          selectedAssetId={selectedAssetId}
          onSelectAsset={setSelectedAssetId}
        />

        {selectedAsset && (
          <AssetDetailPanel
            key={selectedAsset.id} // new asset -> fresh panel state (no leftover error or pending command)
            asset={selectedAsset}
            onClose={clearSelection}
            onCommand={sendCommand}
          />
        )}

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

        {assetsState.status === 'success' && assetsState.refreshError && (
          <div className="map-status map-status--warning" role="status">
            Connection to the control system lost. Showing the last known state, retrying…
          </div>
        )}
      </main>
    </div>
  );
}
