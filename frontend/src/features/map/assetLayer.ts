import Graphic from '@arcgis/core/Graphic.js';
import Point from '@arcgis/core/geometry/Point.js';
import FeatureLayer from '@arcgis/core/layers/FeatureLayer.js';
import type { Asset } from '../../types/grid';
import { createStatusRenderer } from './statusStyle';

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
 * Styled by status (color + shape + size) via a UniqueValueRenderer.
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
    renderer: createStatusRenderer(),
  });
}