import '@arcgis/map-components/components/arcgis-legend';
import '@arcgis/map-components/components/arcgis-map';
import '@arcgis/map-components/components/arcgis-zoom';
import { isAbortError } from '@arcgis/core/core/promiseUtils.js';
import type FeatureLayer from '@arcgis/core/layers/FeatureLayer.js';
import type FeatureLayerView from '@arcgis/core/views/layers/FeatureLayerView.js';
import { useEffect, useRef, useState } from 'react';
import type { Asset } from '../../types/grid';
import { createAssetLayer, objectIdOf } from './assetLayer';

/** Redlands, California: center of the mock grid. [longitude, latitude] */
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

  // The current layer. A ref, not state: it is never rendered, so changing it
  // should not trigger a re-render.
  const layerRef = useRef<FeatureLayer | null>(null);

  // Effect 1: create the asset layer and zoom to fit.
  useEffect(() => {
    if (!mapElement || assets.length === 0) return;

    let cancelled = false;
    const layer = createAssetLayer(assets);
    layerRef.current = layer;
    mapElement.map?.add(layer);

    layer
      .queryExtent()
      .then(({ extent }) => {
        if (!cancelled && extent) return mapElement.goTo(extent.expand(1.4));
      })
      .catch(logUnlessAborted('Failed to zoom to grid assets'));

    return () => {
      cancelled = true;
      layerRef.current = null;
      mapElement.map?.remove(layer);
      layer.destroy();
    };
  }, [mapElement, assets]);

  // Effect 2: highlight the selected asset and bring it into view.
  // Declared after Effect 1, so the layer exists. Works the same whether the
  // selection came from a map click or from the alerts list.
  useEffect(() => {
    const layer = layerRef.current;
    if (!mapElement || !layer || !selectedAssetId) return;

    const asset = assets.find((candidate) => candidate.id === selectedAssetId);
    const objectId = objectIdOf(assets, selectedAssetId);
    if (!asset || objectId === undefined) return;

    let cancelled = false;
    let highlight: { remove(): void } | undefined;

    mapElement
      .whenLayerView(layer)
      .then((layerView) => {
        if (!cancelled) highlight = (layerView as FeatureLayerView).highlight(objectId);
      })
      .catch(logUnlessAborted('Failed to highlight asset'));

    // Fly to the asset. Never zoom OUT: keep the user's zoom if they are closer already.
    mapElement
      .goTo(
        {
          target: [asset.location.longitude, asset.location.latitude],
          zoom: Math.max(mapElement.zoom, FOCUS_ZOOM),
        },
        { duration: FOCUS_DURATION_MS },
      )
      .catch(logUnlessAborted('Failed to focus asset'));

    // Remove the old highlight before highlighting a new asset (or on deselect).
    return () => {
      cancelled = true;
      highlight?.remove();
    };
  }, [mapElement, assets, selectedAssetId]);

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