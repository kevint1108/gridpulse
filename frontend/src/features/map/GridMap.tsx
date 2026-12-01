import '@arcgis/map-components/components/arcgis-map';
import '@arcgis/map-components/components/arcgis-zoom';

/** Redlands, California: center of the mock grid. [longitude, latitude] */
const INITIAL_CENTER = [-117.19, 34.07];
const INITIAL_ZOOM = 11;

export function GridMap() {
    return (
      <arcgis-map basemap="arcgis/navigation" center={INITIAL_CENTER} zoom={INITIAL_ZOOM}>
        <arcgis-zoom slot="top-left" />
      </arcgis-map>
    );
}