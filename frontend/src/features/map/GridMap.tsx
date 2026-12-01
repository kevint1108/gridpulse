import '@arcgis/map-components/components/arcgis-legend';
import '@arcgis/map-components/components/arcgis-map';
import '@arcgis/map-components/components/arcgis-zoom';
import { isAbortError } from '@arcgis/core/core/promiseUtils.js';
import { useEffect, useState } from 'react';
import type { Asset } from '../../types/grid';
import { createAssetLayer } from './assetLayer';

/** Redlands, California: center of the mock grid. [longitude, latitude] */
const INITIAL_CENTER = [-117.19, 34.07];
const INITIAL_ZOOM = 11;

interface GridMapProps {
  readonly assets: readonly Asset[];
}

export function GridMap({ assets }: GridMapProps) {
  // Set once the map's view is ready; drives the effect below.
  const [mapElement, setMapElement] = useState<HTMLArcgisMapElement | null>(null);

  useEffect(() => {
    if (!mapElement || assets.length === 0) return;

    let cancelled = false;
    const layer = createAssetLayer(assets);
    mapElement.map?.add(layer);

    // Zoom so every asset is visible, with some padding around them.
    layer
      .queryExtent()
      .then(({ extent }) => {
        if (!cancelled && extent) return mapElement.goTo(extent.expand(1.4));
      })
      .catch((error: unknown) => {
        if (!cancelled && !isAbortError(error)) {
          console.error('Failed to zoom to grid assets', error);
        }
      });

    // Cleanup: runs before the next effect and on unmount. No leaked layers.
    return () => {
      cancelled = true;
      mapElement.map?.remove(layer);
      layer.destroy();
    };
  }, [mapElement, assets]);

  return (
    <arcgis-map
      basemap="arcgis/navigation"
      center={INITIAL_CENTER}
      zoom={INITIAL_ZOOM}
      onarcgisViewReadyChange={(event) => setMapElement(event.target)}
    >
      <arcgis-zoom slot="top-left" />
      <arcgis-legend slot="bottom-left" />
    </arcgis-map>
  );
}