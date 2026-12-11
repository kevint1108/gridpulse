# GridPulse frontend

React 19 + TypeScript + Vite app that shows the grid on an ArcGIS map and talks to the Spring Boot API.
See the [main README](../README.md) for the full picture.

## Scripts

| Command | What it does |
|---|---|
| `npm run dev` | Dev server on http://localhost:5173, proxies `/api` to the backend on port 8081 |
| `npm test` | Vitest unit tests (alert sorting, response validation, HTTP client) |
| `npm run lint` | ESLint |
| `npm run build` | Type-check (`tsc -b`) and production build into `dist/` |

## Configuration

Copy `.env.example` to `.env.local` and set `VITE_ARCGIS_API_KEY` (Basemap styles privilege only, referrer-restricted).
`.env.local` is git-ignored. `VITE_*` values end up in the public bundle, so they are configuration, not secrets.

## Where things live

| Folder | Contents |
|---|---|
| `src/types/` | Domain model shared by every layer |
| `src/services/` | `TelemetryService` interface; `http/` client + runtime validation; `mock/` offline data |
| `src/features/map/` | ArcGIS map, asset layer sync, status styles |
| `src/features/assets/` | Asset polling hook and detail panel with commands |
| `src/features/alerts/` | Alert polling hook, sorting and alerts panel |
| `src/features/shared/` | `usePolling` |
| `src/config/` | Typed, validated environment variables and ArcGIS setup |
