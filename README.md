# GridPulse

[![CI](https://github.com/kevint1108/gridpulse/actions/workflows/ci.yml/badge.svg)](https://github.com/kevint1108/gridpulse/actions/workflows/ci.yml)
[![Deploy](https://github.com/kevint1108/gridpulse/actions/workflows/deploy.yml/badge.svg)](https://github.com/kevint1108/gridpulse/actions/workflows/deploy.yml)

**Live demo:** https://d3d13duls8afi1.cloudfront.net (React app on S3 + CloudFront, Spring Boot API in Docker on EC2, same HTTPS origin)

Geospatial smart-grid monitoring and control dashboard. Operators see every substation, transformer and feeder on an interactive map, colored by **live** health, get alerts the moment a threshold is crossed, and can open or close breakers from the browser.

![GridPulse live dashboard: active alerts, map and asset commands](docs/screenshots/sprint-2-live-dashboard.png)

> **Status:** All 3 sprints complete. The React map runs against a live Java Spring Boot control-system API with a telemetry simulator, threshold alerts and operator commands. Sprint 3 added CI, an AWS deployment and continuous deployment: every green merge to `main` ships itself to the live site.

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
| Cloud | AWS S3 + CloudFront, EC2 + Docker, IAM (OIDC), Systems Manager |
| CI/CD | GitHub Actions (CI on every PR, deploy on green `main`), GitHub Container Registry |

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
├── .github/workflows/       ci.yml (tests on every PR) · deploy.yml (CD to AWS)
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
    CF -- "default (*)<br/>Origin Access Control" --> S3[("S3 bucket<br/>private React build")]
    CF -- "/api/*<br/>no caching, all methods" --> EC2["EC2 t3.micro<br/>Docker: Spring Boot API :8081"]
```

- **One origin for the browser:** CloudFront routes `/api/*` to the API and everything else to S3, so the production app calls the same relative `/api/v1` URLs as in development. No CORS configuration is needed.
- **Static hosting:** `npm run build` output (`frontend/dist`) lives in a **private** S3 bucket. Only CloudFront can read it, through **Origin Access Control**.
- **API hosting:** the backend runs as a Docker container (multi-stage `backend/Dockerfile`: JDK build stage, JRE-only non-root runtime) on an Amazon Linux 2023 EC2 instance, with `--restart unless-stopped`.
- **Network lockdown:** the instance's security group allows port 8081 **only from the CloudFront origin-facing prefix list**, and SSH only from EC2 Instance Connect. Nothing is open to `0.0.0.0/0`.
- **Caching:** `/api/*` uses `CachingDisabled` (telemetry changes every 3 s). Vite fingerprints every static asset (`index-<hash>.js`), so those are cached for a year while `index.html` is served with `no-cache`; each deploy also invalidates CloudFront.
- **API key safety:** the ArcGIS key is public by nature (it ships in the bundle), so it only has the **Basemap styles** privilege and is restricted to the `localhost` and CloudFront referrers.
- **Cost guardrails:** AWS Free plan credits, a monthly AWS Budget alert, `t3.micro` with **standard** CPU credits (no surprise burst charges), no WAF, no custom domain.

### Continuous deployment

Every merge to `main` deploys itself ([`.github/workflows/deploy.yml`](.github/workflows/deploy.yml)):

```mermaid
flowchart LR
    PR["Pull request"] --> CI["CI<br/>tests, lint, build"]
    CI -- "green on main" --> Deploy["Deploy workflow"]
    Deploy -- "OIDC, short-lived role" --> AWS["AWS"]
    Deploy --> FE["Frontend: build, S3 sync,<br/>CloudFront invalidation"]
    Deploy --> BE["API: Docker image to GHCR,<br/>restart on EC2 via SSM,<br/>wait for /actuator/health"]
```

- **Only green code ships:** the workflow is triggered by a successful CI run on `main` (`workflow_run`), and checks out the exact commit CI tested. It can also be started by hand.
- **No stored AWS keys:** GitHub Actions signs in with **OIDC**. The IAM role trusts only `repo:kevint1108/gridpulse:ref:refs/heads/main` and is limited to one S3 bucket, one CloudFront distribution and SSM commands on one instance.
- **Frontend:** built with the ArcGIS key from a repository secret; hashed assets are uploaded with a one-year immutable cache, `index.html` with `no-cache`; then CloudFront is invalidated.
- **API:** the image is built on GitHub's runner, tagged with the commit SHA and pushed to GitHub Container Registry. An SSM Run Command pulls it on the EC2 instance, swaps the container and waits for `/actuator/health`; if the API does not come up, the job fails and prints the container log. No SSH port is used.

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
- **Continuous deployment**: a green CI run on `main` deploys the frontend and the API to AWS with OIDC (no stored keys)
- Secret scanning on every pull request; API keys never committed

## Roadmap

- [x] **Sprint 1: Map UI** (React, TypeScript, ArcGIS)
- [x] **Sprint 2: Control system API** (Spring Boot telemetry simulator, threshold alerts, breaker commands, live dashboard)
- [x] **Sprint 3: Cloud & CI/CD** (GitHub Actions CI and CD with OIDC, AWS S3 + CloudFront, Docker on EC2 behind CloudFront)

<details>
<summary>Sprint 1 screenshot (map UI with mock data)</summary>

![GridPulse Sprint 1 dashboard](docs/screenshots/sprint-1-dashboard.png)

</details>
