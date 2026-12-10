# GridPulse — Architecture & Sprint Roadmap

## Overview
GridPulse is a geospatial control-room dashboard: a React + TypeScript SPA renders grid assets (substations, transformers, feeders) on an ArcGIS map, color-coded by live health. A Spring Boot "control system" API simulates telemetry (voltage, load %, temperature) on a schedule, evaluates thresholds to raise alerts, and accepts state-control commands (open/close breaker, acknowledge alert). Both run on AWS: the SPA from S3 behind CloudFront, the API as a Docker container on one free-plan EC2 instance, with CloudFront routing `/api/*` to it so everything is served over HTTPS from one domain.

## Stack (versions as of Dec 2026)
- Frontend: Vite 8 + React 19 + TypeScript (strict), `@arcgis/map-components` + `@arcgis/core` 5.2.x, ESLint, Vitest 5.1, Node 26 LTS
- Backend: Java 21 LTS (Temurin), Spring Boot 4.2.0 (webmvc, validation, actuator), Maven Wrapper, port 8081 (Apache holds 8080 locally), in-memory store (no DB), `@Scheduled` simulator
- Cloud: S3 + CloudFront, EC2 (t3/t4g micro) + Docker, GitHub Actions (OIDC to AWS)
- Workflow: GitHub Flow (main + feature branches, PRs, squash merge), GitHub Issues/Projects for stories

## Progress log
- Repo: https://github.com/kevint1108/gridpulse (local: C:\Users\terik\Documents\GitHub\gridpulse, Windows + PowerShell + VS Code)
- SPRINT 1 COMPLETE (Dec 1, 2026).
  - US-1 (#5, #6, #7): domain types, mock TelemetryService, typed env config (fail fast), `<arcgis-map>` centered on Redlands CA, 8 assets in client-side FeatureLayer, zoom to fit.
  - US-2 (#8): `statusStyle.ts` (`Record<AssetStatus, StatusStyle>`), UniqueValueRenderer color + shape + size, `<arcgis-legend>`.
  - US-3 (#9): hitTest click → `onSelectAsset`, `outFields: ['assetId']` (gotcha), FeatureLayerView highlight, accessible `AssetDetailPanel`, selection state lifted to App (stores id).
  - US-4 (#10): `useAlerts`, pure `sortAlerts`, `AlertsPanel` (loading/error/empty/list, aria-current), shared `StatusSymbol`, GridMap flies to selection, 2-column responsive dashboard.
  - README (#11).
- SPRINT 2 COMPLETE (Dec 10, 2026; milestone was due Dec 9; 11/11 issues closed). 74 backend tests + 18 Vitest tests, all green. Full stack verified live in the browser.
  - US-5 (#17, issue #12): records `GeoPoint`/`Telemetry`/`Asset`/`Alert` + enums, `AssetRepository` interface, `InMemoryAssetRepository` (ConcurrentSkipListMap, `List.copyOf` snapshots, SeedData = same 8 Redlands assets as the frontend mock), `AssetController` (`/api/v1/assets`, `/{id}`), `ApiExceptionHandler` → RFC 9457 ProblemDetail 404.
  - US-6 (#18 + #19, issue #13): package `simulation`.
    - `StatusRules`: OFFLINE if 0 kV; CRITICAL load ≥100 or temp ≥105; WARNING load ≥85 or temp ≥90; else NORMAL.
    - `AssetProfile`: nominal voltage snapped to 115/69/12.47 kV (type default when offline), baseline load by type (60/55/50).
    - `TelemetryModel` (pure; injected `RandomGenerator` + `Instant`): load mean reversion 0.1 + Gaussian noise 2; temp target 30 + 0.45·load, lag 0.3; voltage ±0.5%; faults OVERLOAD +45 / OVERHEAT +40 / OUTAGE; offline cools, 10%/tick crew restore to nominal.
    - `SimulatorProperties` (`@ConfigurationProperties("gridpulse.simulator")`, validated: enabled, interval-ms 3000, fault-probability 0.02, seed), `SimulationConfig` (`@EnableScheduling`, beans `TelemetryModel`, `Clock`), `TelemetrySimulator` (`@Scheduled`, `@ConditionalOnProperty`, logs only status changes).
  - US-7 (#20, issue #14): package `alert`. `AlertRules` (pure, reuses StatusRules thresholds, messages formatted with Locale.ROOT), `AlertCondition` OVERLOAD/OVERHEAT/OUTAGE, `AlertEngine` (`synchronized evaluate`, ConcurrentHashMap keyed by (assetId, condition): raise / keep (no duplicates) / replace on severity change / clear; evaluates seed data at startup → 5 alerts; ids "alt-N"), `GET /api/v1/alerts` (unacknowledged, CRITICAL first, newest first). Simulator calls `alerts.evaluate(updated, now)`.
  - US-8 (squash 58ed821, issue #15): package `control` (`CommandType` OPEN_BREAKER/CLOSE_BREAKER/RESET, `CommandRequest` @NotNull, idempotent `GridCommandService`, `CommandController` POST `/api/v1/assets/{id}/commands` → updated asset). `BreakerRegistry` (simulator keeps an open-breaker asset at 0 kV via `TelemetryModel.deEnergized`, no crew restore), `AssetProfiles` bean shared by simulator + commands, `TelemetryModel.nominal(profile, now)`. Simulator tick and commands both `synchronized (repository)` (no lost updates). `AlertEngine.acknowledge` + POST `/api/v1/alerts/{id}/ack`; acknowledged alerts stay tracked (no re-raise), escalation raises a new one. `ApiExceptionHandler extends ResponseEntityExceptionHandler` → 400 problem+json for bad JSON / unknown enum / @Valid; 404 for unknown asset/alert. Mutating controller tests use `@DirtiesContext(AFTER_EACH_TEST_METHOD)`.
  - US-9 (#22, issue #16): frontend live. `services/http/httpTelemetryService.ts` (relative `/api/v1`, injectable `fetchFn`, `ApiError` from problem detail), `services/http/parse.ts` (hand-written runtime validation, `InvalidResponseError` with exact path), `TelemetryService` gained `sendCommand` + `acknowledgeAlert` + optional AbortSignal (mock implements them too). `features/shared/usePolling.ts` (3 s chained setTimeout, AbortController, keeps last data + `refreshError`, `refresh()`); `useAssets`/`useAlerts` return `{ state, refresh }`. GridMap rewritten: empty layer created once, `syncAssetLayer` uses `applyEdits` (update in place by ObjectID looked up via assetId), zoom-to-fit once, highlight via `objectIdOf(layer, id)`, fly-to depends on lon/lat primitives. Detail panel: Open/Close breaker + Reset; AlertsPanel: Acknowledge (sibling button). Vite proxy `/api` → localhost:8081; `npm test` runs Vitest (node env, `src/**/*.test.ts`).
- Backlog: expose breaker state in the API (Close breaker is a no-op on fault-offline assets; Reset is the right action there); `@NullMarked` packages; alert id tie-break is lexicographic (alt-10 < alt-2); Prettier, eslint-plugin-jsx-a11y.
- Next: close milestones Sprint 1 + 2 on GitHub; Sprint 3 (AWS + CI/CD + README). Ask before any paid AWS service; set a $1 budget alert first.
- Teaching mode: Sprint 1 → US-6 the user typed code step by step ("A"). From US-7 on the user chose "B": Claude writes files into the project via the device bridge; the user runs tests, commits, opens PRs and merges. The user plans to study everything afterwards from a study-notes doc Claude writes at the end (architecture, per-story design, interview Q&A in English, debugging stories). Claude pre-checks pure Java with javac + stubs, and the frontend fully (npm ci, tsc, eslint, vitest, vite build) in the sandbox; Spring/MockMvc only runs on the user's machine.
- Lessons:
  - After a squash merge always `git switch main && git pull --ff-only` and branch fresh; if a feature branch still carries a squashed commit, `git rebase origin/main` (Git skips the already-applied patch) then `git push --force-with-lease`. Creating the next branch before pulling bases it on old main (happened with US-8; fixed by deleting and recreating the branch).
  - Run `git status` before rebase/commit; something in VS Code (Copilot/extension) has twice silently changed Java 21 → 25 (pom.xml, README). Discard with `git restore`.
  - New files: check `src/main` vs `src/test` (AssetProfile was created in test/, then lost while moving; untracked files can't be recovered by Git).
  - Draft PR only for unfinished stories; `Closes #N` only in the PR that finishes the story (PR #18 closed #13 early and it had to be reopened).
  - Leave Projects empty on PRs, but keep issues on the board (issue #14 was accidentally removed once).
  - Only one process per port (second `spring-boot:run` exits with code 1). PowerShell `Invoke-RestMethod` throws on 4xx; read the body with `$_.ErrorDetails.Message`.
  - VS Code "Null type safety" warnings on method refs come from JDT null analysis triggered by Spring 7 JSpecify annotations; Maven ignores them.
- Mock interview pending (Q2–Q8: as const vs enum, readonly + React, ISO string vs Date, id-based selection, API key protection, debugging story, accessibility).

## Sprint 1 — Map UI ✅
- US-1 Operator sees all grid assets on a basemap ✅
- US-2 Assets are color-coded by status ✅
- US-3 Clicking an asset shows a detail panel with telemetry ✅
- US-4 Side panel lists active alerts; clicking one zooms to the asset ✅

## Sprint 2 — Control System API ✅
- US-5 `GET /api/v1/assets`, `GET /api/v1/assets/{id}` ✅
- US-6 Simulator updates telemetry every N seconds with occasional faults ✅
- US-7 Threshold engine raises/clears alerts; `GET /api/v1/alerts` ✅
- US-8 `POST /api/v1/assets/{id}/commands` (OPEN_BREAKER, CLOSE_BREAKER, RESET), `POST /api/v1/alerts/{id}/ack` ✅
- US-9 Frontend polls the API; validation, error handling, unit + controller tests ✅

## Sprint 3 — AWS + CI/CD + Docs
- US-10 Frontend on S3 + CloudFront (OAC, private bucket)
- US-11 API Dockerized on EC2; CloudFront `/api/*` behavior → EC2 origin
- US-12 GitHub Actions: test on PR, deploy on merge to main
- US-13 README with architecture diagram, screenshots, live link; AWS Budgets alert at $1

## Cost guardrails
- New AWS accounts (post July 15 2025): Free plan = $100–$200 credits, expires at 6 months or when credits run out. EC2 usage draws down credits.
- Avoid: Application Load Balancer, NAT Gateway, Elastic Beanstalk load-balanced environments, RDS. Watch public IPv4 charges.
- Set an AWS Budgets alert before launching anything.
