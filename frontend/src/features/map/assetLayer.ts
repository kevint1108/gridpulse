import Graphic from '@arcgis/core/Graphic.js';
import Point from '@arcgis/core/geometry/Point.js';
import FeatureLayer from '@arcgis/core/layers/FeatureLayer.js';
import SimpleRenderer from '@arcgis/core/renderers/SimpleRenderer.js';
import SimpleMarkerSymbol from '@arcgis/core/symbols/SimpleMarkerSymbol.js';
import type { Asset } from '../../types/grid';

/** Flattens one domain Asset into an ArcGIS Graphic (geometry + attribute table row). */
function toGraphic(asset: Asset, index: number): Graphic {
  return new Graphic({
    geometry: new Point({
      longitude: asset.location.longitude,
      latitude: asset.location.latitude,
    }),
    attributes: {
      ObjectID: index + 1,
      assetId: asset.id,
      name: asset.name,
      assetType: asset.type,
      status: asset.status,
      voltageKv: asset.telemetry.voltageKv,
      loadPercent: asset.telemetry.loadPercent,
      temperatureC: asset.telemetry.temperatureC,
      recordedAt: asset.telemetry.recordedAt,
    },
  });
}

/**
 * Client-side FeatureLayer built from in-memory assets.
 * A FeatureLayer (not a GraphicsLayer) so US-2 can style it with a
 * renderer keyed on the `status` field, and US-3 can query and highlight it.
 */
export function createAssetLayer(assets: readonly Asset[]): FeatureLayer {
  return new FeatureLayer({
    title: 'Grid assets',
    source: assets.map(toGraphic),
    objectIdField: 'ObjectID',
    geometryType: 'point',
    spatialReference: { wkid: 4326 },
    fields: [
      { name: 'ObjectID', type: 'oid' },
      { name: 'assetId', type: 'string' },
      { name: 'name', type: 'string' },
      { name: 'assetType', type: 'string' },
      { name: 'status', type: 'string' },
      { name: 'voltageKv', type: 'double' },
      { name: 'loadPercent', type: 'double' },
      { name: 'temperatureC', type: 'double' },
      { name: 'recordedAt', type: 'string' },
    ],
    // Temporary single-color style; replaced by a status-based renderer in US-2.
    renderer: new SimpleRenderer({
      symbol: new SimpleMarkerSymbol({
        style: 'circle',
        size: 12,
        color: '#2563eb',
        outline: { color: 'white', width: 1.5 },
      }),
    }),
  });
}