import '@arcgis/map-components/components/arcgis-legend';
import '@arcgis/map-components/components/arcgis-map';
import '@arcgis/map-components/components/arcgis-zoom';
import { isAbortError } from '@arcgis/core/core/promiseUtils.js';
import type FeatureLayer from '@arcgis/core/layers/FeatureLayer.js';
import type FeatureLayerView from '@arcgis/core/views/layers/FeatureLayerView.js';
import { useEffect, useRef, useState } from 'react';
import type { Asset } from '../../types/grid';
import { createAssetLayer, objectIdOf, syncAssetLayer } from './assetLayer';

/** Redlands, California: center of the grid. [longitude, latitude] */
const INITIAL_CENTER = [-117.19, 34.07];
const INITIAL_ZOOM = 11;

/** Street-level zoom used when focusing a selected asset. */
const FOCUS_ZOOM = 13;
const FOCUS_DURATION_MS = 800;

interface GridMapProps {
  readonly assets: readonly Asset[];
  readonly selectedAssetId: string | null;
  /** Called with an asset id when one is clicked, or null when empty map is clicked. */
  readonly onSelectAsset: (assetId: string | null) => void;
}

/** Interrupted map operations (e.g. a goTo cut short) reject with AbortError: not a real failure. */
function logUnlessAborted(message: string) {
  return (error: unknown) => {
    if (!isAbortError(error)) console.error(message, error);
  };
}

export function GridMap({ assets, selectedAssetId, onSelectAsset }: GridMapProps) {
  // Set once the map's view is ready; drives the effects below.
  const [mapElement, setMapElement] = useState<HTMLArcgisMapElement | null>(null);

  // The asset layer. A ref, not state: it is never rendered, so changing it
  // should not trigger a re-render.
  const layerRef = useRef<FeatureLayer | null>(null);
  // Zoom to fit only after the first data arrives, never on later refreshes.
  const hasZoomedToFitRef = useRef(false);

  // Location of the selected asset. Primitives, so polling (new objects, same values) does not re-run the fly-to.
  const selectedAsset = assets.find((asset) => asset.id === selectedAssetId);
  const selectedLongitude = selectedAsset?.location.longitude;
  const selectedLatitude = selectedAsset?.location.latitude;

  // Effect 1: create the asset layer once, when the map is ready.
  useEffect(() => {
    if (!mapElement) return;

    const layer = createAssetLayer();
    layerRef.current = layer;
    mapElement.map?.add(layer);

    return () => {
      layerRef.current = null;
      hasZoomedToFitRef.current = false;
      mapElement.map?.remove(layer);
      layer.destroy();
    };
  }, [mapElement]);

  // Effect 2: on every refresh, update the features in place (no flicker, highlight kept).
  useEffect(() => {
    const layer = layerRef.current;
    if (!mapElement || !layer || assets.length === 0) return;

    let cancelled = false;
    syncAssetLayer(layer, assets)
      .then(async () => {
        if (cancelled || hasZoomedToFitRef.current) return;
        hasZoomedToFitRef.current = true;
        const { extent } = await layer.queryExtent();
        if (!cancelled && extent) await mapElement.goTo(extent.expand(1.4));
      })
      .catch(logUnlessAborted('Failed to update grid assets'));

    return () => {
      cancelled = true;
    };
  }, [mapElement, assets]);

  // Effect 3: highlight the selected asset. Works the same whether the selection
  // came from a map click or from the alerts list.
  useEffect(() => {
    const layer = layerRef.current;
    if (!mapElement || !layer || !selectedAssetId) return;

    let cancelled = false;
    let highlight: { remove(): void } | undefined;

    Promise.all([mapElement.whenLayerView(layer), objectIdOf(layer, selectedAssetId)])
      .then(([layerView, objectId]) => {
        if (!cancelled && objectId !== undefined) {
          highlight = (layerView as FeatureLayerView).highlight(objectId);
        }
      })
      .catch(logUnlessAborted('Failed to highlight asset'));

    // Remove the old highlight before highlighting a new asset (or on deselect).
    return () => {
      cancelled = true;
      highlight?.remove();
    };
  }, [mapElement, selectedAssetId]);

  // Effect 4: bring the selected asset into view. Never zoom OUT: keep the user's zoom if they are closer already.
  useEffect(() => {
    if (!mapElement || selectedLongitude === undefined || selectedLatitude === undefined) return;

    mapElement
      .goTo(
        { target: [selectedLongitude, selectedLatitude], zoom: Math.max(mapElement.zoom, FOCUS_ZOOM) },
        { duration: FOCUS_DURATION_MS },
      )
      .catch(logUnlessAborted('Failed to focus asset'));
  }, [mapElement, selectedAssetId, selectedLongitude, selectedLatitude]);

  return (
    <arcgis-map
      basemap="arcgis/navigation"
      center={INITIAL_CENTER}
      zoom={INITIAL_ZOOM}
      onarcgisViewReadyChange={(event) => setMapElement(event.target)}
      onarcgisViewClick={(event) => {
        const layer = layerRef.current;
        if (!mapElement || !layer) return;

        // Ask the map what is under the click, limited to our asset layer.
        mapElement
          .hitTest(event.detail, { include: [layer] })
          .then((response) => {
            for (const result of response.results) {
              if (result.type === 'graphic') {
                const assetId: unknown = result.graphic.attributes?.assetId;
                if (typeof assetId === 'string') {
                  onSelectAsset(assetId);
                  return;
                }
              }
            }
            onSelectAsset(null); // clicked empty map: deselect
          })
          .catch(logUnlessAborted('Hit test failed'));
      }}
    >
      <arcgis-zoom slot="top-left" />
      <arcgis-legend slot="bottom-left" />
    </arcgis-map>
  );
}
