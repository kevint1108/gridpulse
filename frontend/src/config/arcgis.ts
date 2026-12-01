import esriConfig from '@arcgis/core/config.js';
import { env } from './env';

/**
 * Global ArcGIS SDK configuration.
 * Must run once, before any map component renders.
 */
export function configuredArcGIS(): void {
    esriConfig.apiKey = env.arcgisApiKey; 
}