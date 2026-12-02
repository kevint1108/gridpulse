# GridPulse

Geospatial smart-grid monitoring and control dashboard. Operators see every substation, transformer and feeder on an interactive map, colored by live health, with a prioritized list of active alerts.

![GridPulse dashboard](docs/screenshots/sprint-1-dashboard.png)

> **Status:** Sprint 1 of 3 complete (map UI with mock data). Sprint 2 adds a Java Spring Boot control-system API; Sprint 3 deploys to AWS with CI/CD.

## Features

- **Interactive grid map** built with the ArcGIS Maps SDK for JavaScript (5.x map components)
- **Status at a glance**: assets encoded by color **and** shape **and** size, readable for color-blind users (WCAG 1.4.1), with an auto-generated legend
- **Asset details on click**: voltage, load, temperature and last update; the selected asset is highlighted
- **Active alerts panel**: CRITICAL first, then WARNING, newest first; clicking an alert flies the map to the asset
- **Accessible by design**: semantic HTML, ARIA labels, full keyboard support (Tab, Enter, Esc), visible focus rings
- **Responsive**: two-column dashboard on desktop, stacked layout on small screens

## Tech stack

| Layer | Technology |
|---|---|
| Frontend | React 19, TypeScript (strict), Vite 8, ESLint |
| Mapping | ArcGIS Maps SDK for JavaScript 5.2 (`@arcgis/map-components`, `@arcgis/core`) |
| Backend (Sprint 2) | Java 21, Spring Boot 4 |
| Cloud (Sprint 3) | AWS S3 + CloudFront, EC2 + Docker, GitHub Actions |

## Architecture

```
App (selection state)
├── AlertsPanel ──────► useAlerts ──┐
├── GridMap ──────────► useAssets ──┤
│   └── FeatureLayer + renderer     ├──► TelemetryService (interface)
└── AssetDetailPanel                │       ├── mock implementation   (Sprint 1)
                                    │       └── HTTP client → Spring Boot API (Sprint 2)
                                    └── services/index.ts: the only line that changes
```

- **Typed domain model** (`types/grid.ts`) shared by every layer
- **Programming to an interface**: UI depends on `TelemetryService`, not on where data comes from
- **Lifted, id-based selection state**: map, list and details panel stay in sync automatically

## Project structure

```
gridpulse/
├── frontend/          React + TypeScript + ArcGIS app
│   └── src/
│       ├── types/     Domain model (Asset, Telemetry, Alert)
│       ├── services/  TelemetryService interface + mock implementation
│       ├── config/    Typed, validated environment variables
│       └── features/  map/, assets/, alerts/
├── backend/           Spring Boot API (Sprint 2)
└── docs/              Screenshots and diagrams
```

## Getting started

**Prerequisites:** Node.js 22+ and a free [ArcGIS Location Platform](https://location.arcgis.com/) account.

1. Create an **API key credential** in your ArcGIS portal with only the **Basemap styles** privilege, restricted to the referrer `http://localhost:5173`.
2. Configure and run:

```bash
cd frontend
cp .env.example .env.local     # then paste your key into VITE_ARCGIS_API_KEY
npm install
npm run dev                    # http://localhost:5173
```

The app fails fast with a clear message if the API key is missing.

## Development workflow

- GitHub Flow: one feature branch per user story, pull requests, squash merge into a protected `main`
- [Conventional Commits](https://www.conventionalcommits.org/) (`feat:`, `fix:`, `docs:`, `chore:`)
- User stories with acceptance criteria tracked in GitHub Issues and a Kanban project board
- Secret scanning on every pull request; API keys never committed

## Roadmap

- [x] **Sprint 1: Map UI** (React, TypeScript, ArcGIS)
- [ ] **Sprint 2: Control system API** (Spring Boot telemetry simulator, threshold alerts, breaker commands)
- [ ] **Sprint 3: Cloud & CI/CD** (AWS S3 + CloudFront, EC2 + Docker, GitHub Actions)