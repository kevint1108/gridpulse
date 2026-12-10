import Graphic from '@arcgis/core/Graphic.js';
import Point from '@arcgis/core/geometry/Point.js';
import FeatureLayer from '@arcgis/core/layers/FeatureLayer.js';
import type { Asset } from '../../types/grid';
import { createStatusRenderer } from './statusStyle';

const OBJECT_ID_FIELD = 'ObjectID';

/** Flattens one domain Asset into an ArcGIS Graphic (geometry + attribute table row). */
function toGraphic(asset: Asset, objectId?: number): Graphic {
  return new Graphic({
    geometry: new Point({
      longitude: asset.location.longitude,
      latitude: asset.location.latitude,
    }),
    attributes: {
      // Only set when updating an existing feature; new features get an id from the layer.
      ...(objectId === undefined ? {} : { [OBJECT_ID_FIELD]: objectId }),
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
 * Empty client-side FeatureLayer for grid assets, styled by status (color + shape + size).
 * Created once; syncAssetLayer() keeps its features up to date.
 */
export function createAssetLayer(): FeatureLayer {
  return new FeatureLayer({
    title: 'Grid assets',
    source: [],
    objectIdField: OBJECT_ID_FIELD,
    outFields: ['assetId'],
    geometryType: 'point',
    spatialReference: { wkid: 4326 },
    fields: [
      { name: OBJECT_ID_FIELD, type: 'oid' },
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

/** Map of assetId -> ObjectID for every feature currently in the layer. */
async function objectIdsByAssetId(layer: FeatureLayer): Promise<Map<string, number>> {
  const { features } = await layer.queryFeatures({
    where: '1=1',
    outFields: [OBJECT_ID_FIELD, 'assetId'],
    returnGeometry: false,
  });
  const ids = new Map<string, number>();
  for (const feature of features) {
    const assetId: unknown = feature.attributes?.assetId;
    const objectId: unknown = feature.attributes?.[OBJECT_ID_FIELD];
    if (typeof assetId === 'string' && typeof objectId === 'number') ids.set(assetId, objectId);
  }
  return ids;
}

/**
 * Brings the layer in line with the latest assets: update existing features in place,
 * add new ones, delete removed ones. Updating in place (same ObjectIDs) keeps the
 * highlight and avoids flicker, unlike rebuilding the layer on every poll.
 */
export async function syncAssetLayer(layer: FeatureLayer, assets: readonly Asset[]): Promise<void> {
  const existing = await objectIdsByAssetId(layer);
  const addFeatures: Graphic[] = [];
  const updateFeatures: Graphic[] = [];

  for (const asset of assets) {
    const objectId = existing.get(asset.id);
    if (objectId === undefined) {
      addFeatures.push(toGraphic(asset));
    } else {
      updateFeatures.push(toGraphic(asset, objectId));
      existing.delete(asset.id);
    }
  }
  // Whatever is left in `existing` is no longer in the API response.
  const deleteFeatures = [...existing.values()].map((objectId) => ({ objectId }));

  if (addFeatures.length + updateFeatures.length + deleteFeatures.length > 0) {
    await layer.applyEdits({ addFeatures, updateFeatures, deleteFeatures });
  }
}

/** The layer's ObjectID for a domain asset id (needed to highlight it), if the asset is on the map. */
export async function objectIdOf(layer: FeatureLayer, assetId: string): Promise<number | undefined> {
  return (await objectIdsByAssetId(layer)).get(assetId);
}
