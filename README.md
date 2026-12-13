# GridPulse

[![CI](https://github.com/kevint1108/gridpulse/actions/workflows/ci.yml/badge.svg)](https://github.com/kevint1108/gridpulse/actions/workflows/ci.yml)

**Live demo (frontend):** https://d3d13duls8afi1.cloudfront.net · the control-system API is not deployed yet, so the live site shows the map with an "API unavailable" message until Sprint 3 (US-11) ships.

Geospatial smart-grid monitoring and control dashboard. Operators see every substation, transformer and feeder on an interactive map, colored by **live** health, get alerts the moment a threshold is crossed, and can open or close breakers from the browser.

![GridPulse live dashboard: active alerts, map and asset commands](docs/screenshots/sprint-2-live-dashboard.png)

> **Status:** Sprint 2 of 3 complete. The React map runs against a live Java Spring Boot control-system API with a telemetry simulator, threshold alerts and operator commands. Sprint 3 adds CI/CD (done) and deploys to AWS (frontend live on S3 + CloudFront; API on EC2 in progress).

## Features

**Live control-room dashboard (React + ArcGIS)**
- **Interactive grid map** built with the ArcGIS Maps SDK for JavaScript (5.x map components)
- **Live updates every 3 seconds**: colors, readings and alerts refresh on their own; the map updates features in place (no flicker, no re-zoom)
- **Status at a glance**: color **and** shape **and** size, readable for color-blind users (WCAG 1.4.1), with an auto-generated legend
- **Asset details and commands**: voltage, load, temperature, last update; **Open breaker / Close breaker / Reset** buttons
- **Active alerts panel**: CRITICAL first, newest first; click to fly to the asset, **Acknowledge** to dismiss
- **Resilient**: if the API is briefly unreachable, the last known state stays on screen with a "retrying" banner
- **Accessible by design**: semantic HTML, ARIA labels, full keyboard support (Tab, Enter, Esc), visible focus rings

**Control-system API (Java + Spring Boot)**
- **Telemetry simulator**: every asset drifts realistically (mean-reverting load, thermal lag, voltage noise), with random overloads, overheating and outages
- **Status from thresholds**: NORMAL / WARNING / CRITICAL / OFFLINE derived from load and temperature rules, never set randomly
- **Alerts engine**: raises an alert with a human-readable cause, never duplicates it, escalates WARNING → CRITICAL, clears it on recovery
- **Operator commands**: open a breaker and the asset stays de-energized until an operator closes it
- **Consistent errors**: every 400 and 404 is [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) problem-detail JSON

| Asset details and breaker commands | |
|---|---|
| ![Asset detail panel with Close breaker and Reset](docs/screenshots/sprint-2-asset-commands.png) | Selecting an asset (on the map or from an alert) highlights it, flies the map to it and opens its live readings. Commands are idempotent and the dashboard refreshes immediately after each one. |

## Tech stack

| Layer | Technology |
|---|---|
| Frontend | React 19, TypeScript (strict), Vite 8, ESLint, Vitest |
| Mapping | ArcGIS Maps SDK for JavaScript 5.2 (`@arcgis/map-components`, `@arcgis/core`) |
| Backend | Java 21, Spring Boot 4 (Web MVC, Validation, Actuator), Maven, JUnit 5, AssertJ, MockMvc |
| Cloud (Sprint 3) | AWS S3 + CloudFront, EC2 + Docker, GitHub Actions |

## Architecture

```mermaid
flowchart LR
    subgraph Browser["Browser: React + TypeScript"]
        UI["GridMap · AlertsPanel · AssetDetailPanel"]
        Hooks["usePolling (every 3 s)"]
        Svc["TelemetryService<br/>HTTP client + response validation"]
        UI --> Hooks --> Svc
    end

    Svc -- "/api/v1 (Vite proxy in dev)" --> API

    subgraph Backend["Spring Boot control-system API"]
        API["REST controllers<br/>assets · alerts · commands"]
        Sim["TelemetrySimulator<br/>@Scheduled every 3 s"]
        Model["TelemetryModel + StatusRules<br/>(pure functions)"]
        Alerts["AlertEngine"]
        Repo[("In-memory asset store<br/>thread-safe")]
        Cmd["GridCommandService<br/>+ BreakerRegistry"]

        API --> Repo
        API --> Alerts
        API --> Cmd
        Sim --> Model
        Sim --> Repo
        Sim --> Alerts
        Cmd --> Repo
        Cmd --> Alerts
    end
```

Design choices worth knowing:
- **Programming to an interface**: the UI depends on `TelemetryService`, not on where data comes from. Switching from mock data to the live API changed one line (`services/index.ts`).
- **Functional core, imperative shell**: the simulation and alert rules are pure functions with injected randomness and time (`RandomGenerator`, `Clock`), so every test is deterministic. Spring only wires them together and runs the schedule.
- **Parse, don't validate**: JSON from the API is `unknown` at runtime; `parse.ts` checks every field and fails with the exact path (e.g. `assets[1].telemetry.temperatureC`) instead of crashing a component.
- **Concurrency**: the simulator thread and HTTP request threads share the store; writes are serialized so a scheduled tick can never overwrite an operator command.

## REST API

Base path: `/api/v1`. Errors use `application/problem+json`.

| Method | Path | Description |
|---|---|---|
| `GET` | `/assets` | All assets with their latest telemetry, sorted by id |
| `GET` | `/assets/{id}` | One asset, or 404 |
| `POST` | `/assets/{id}/commands` | Body `{"type": "OPEN_BREAKER" \| "CLOSE_BREAKER" \| "RESET"}` → updated asset; 400 for invalid input, 404 for unknown asset |
| `GET` | `/alerts` | Active (unacknowledged) alerts, CRITICAL first, newest first |
| `POST` | `/alerts/{id}/ack` | Acknowledge an alert → acknowledged alert; 404 if not active |

Simulator settings (`backend/src/main/resources/application.properties`):

| Property | Default | Meaning |
|---|---|---|
| `gridpulse.simulator.enabled` | `true` | Turn the scheduled job on/off (off in API tests) |
| `gridpulse.simulator.interval-ms` | `3000` | Time between ticks |
| `gridpulse.simulator.fault-probability` | `0.02` | Chance per asset per tick of a fault |
| `gridpulse.simulator.seed` | *(random)* | Set to replay exactly the same simulation |

## Project structure

```
gridpulse/
├── frontend/                React + TypeScript + ArcGIS app
│   └── src/
│       ├── types/           Domain model (Asset, Telemetry, Alert, CommandType)
│       ├── services/        TelemetryService interface, HTTP client + validation, mock
│       ├── config/          Typed, validated environment variables
│       └── features/        map/, assets/, alerts/, shared/ (usePolling)
├── backend/                 Spring Boot API (Java 21)
│   └── src/main/java/com/gridpulse/api/
│       ├── domain/          Records and enums shared by every package
│       ├── asset/           Asset repository + GET endpoints
│       ├── simulation/      Telemetry model, status rules, scheduled simulator
│       ├── alert/           Alert rules, alert engine, alert endpoints
│       ├── control/         Operator commands
│       └── web/             Problem-detail error handling
└── docs/screenshots/        Screenshots used in this README
```

## Getting started

**Prerequisites:** Java 21, Node.js 22+, and a free [ArcGIS Location Platform](https://location.arcgis.com/) account.

**1. Backend** (port 8081):

```bash
cd backend
./mvnw spring-boot:run          # Windows: .\mvnw.cmd spring-boot:run
```

**2. Frontend** (port 5173). Create an **API key credential** in your ArcGIS portal with only the **Basemap styles** privilege, restricted to the referrer `http://localhost:5173`, then:

```bash
cd frontend
cp .env.example .env.local      # then paste your key into VITE_ARCGIS_API_KEY
npm install
npm run dev                     # http://localhost:5173
```

In development, Vite proxies `/api` to `http://localhost:8081`, so the browser sees a single origin and no CORS setup is needed. The app fails fast with a clear message if the API key is missing.

## Deployment (AWS)

```mermaid
flowchart LR
    User["Browser"] -- HTTPS --> CF["CloudFront<br/>(CDN, TLS)"]
    CF -- "Origin Access Control (signed requests)" --> S3[("S3 bucket<br/>private, Block Public Access ON")]
```

- **Static hosting:** `npm run build` output (`frontend/dist`) is uploaded to a **private** S3 bucket. Only CloudFront can read it, through **Origin Access Control**; the bucket itself is never public.
- **CDN + HTTPS:** CloudFront serves the site over HTTPS with `index.html` as the default root object.
- **API key safety:** the ArcGIS key is baked into the bundle at build time (it is public by nature), so it is restricted to the **Basemap styles** privilege and to two referrers: `http://localhost:5173` and the CloudFront domain.
- **Cache busting:** Vite fingerprints every asset (`index-<hash>.js`), so only `index.html` can go stale. After each upload, create a CloudFront invalidation for `/*`.
- **Cost:** within the AWS Free plan; no WAF, no custom domain.

Redeploy the frontend:

```bash
cd frontend
npm run build
# upload the *contents* of dist/ to the S3 bucket, then invalidate /* in CloudFront
```

## Testing

| Suite | Command | What it covers |
|---|---|---|
| Backend: 74 tests | `cd backend && ./mvnw test` | Status and alert thresholds (boundary values), telemetry model with seeded randomness, simulator with a fake repository and fixed clock, alert de-duplication / escalation / clearing, controller tests with MockMvc (200 / 400 / 404 problem details) |
| Frontend: 18 tests | `cd frontend && npm test` | Alert sorting, API response validation, HTTP client error handling |

## Development workflow

- GitHub Flow: one feature branch per user story, pull requests, squash merge into a protected `main`
- [Conventional Commits](https://www.conventionalcommits.org/) (`feat:`, `fix:`, `docs:`, `chore:`)
- User stories with acceptance criteria tracked in GitHub Issues, sprint milestones and a Kanban project board
- **Continuous integration** (GitHub Actions): every pull request runs the backend build and 74 tests, plus frontend lint, 18 unit tests, type check and build
- Secret scanning on every pull request; API keys never committed

## Roadmap

- [x] **Sprint 1: Map UI** (React, TypeScript, ArcGIS)
- [x] **Sprint 2: Control system API** (Spring Boot telemetry simulator, threshold alerts, breaker commands, live dashboard)
- [ ] **Sprint 3: Cloud & CI/CD** (GitHub Actions CI ✅, AWS S3 + CloudFront ✅, EC2 + Docker)

<details>
<summary>Sprint 1 screenshot (map UI with mock data)</summary>

![GridPulse Sprint 1 dashboard](docs/screenshots/sprint-1-dashboard.png)

</details>
