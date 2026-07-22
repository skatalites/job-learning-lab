# radar-lab — Architecture and Decisions

## Purpose

Learning project: watch external sources, capture changes over time, generate
findings and reports. The architecture is generic; each use case (GitHub
trends, job listings, prices, weather, flights, SSL) is a different
implementation of the same contract, not a separate project.

## Ubiquitous language (domain)

| Term | Meaning |
|---|---|
| **Watch** | User configuration — what to watch and with which filters |
| **Scan** | The act of fetching new signals from the external source |
| **Signal** | The raw data captured during a scan |
| **Insight** | Processed result — trend, alert, relevant delta |
| **Digest** | Final report consumed by the user |

## Module structure (monorepo)

```
job-learning-lab/
├── docs/
│   ├── ARCHITECTURE.md         (Spanish, source of truth)
│   └── ARCHITECTURE.en.md      (this file)
├── Radar Insights/              Spring Batch MS — orchestrates, persists, exposes API
│   └── src/main/java/.../
│       ├── domain/               Watch, Insight (JPA entities)
│       ├── repository/           Spring Data JPA repositories
│       └── batch/
│           ├── common/           reusable generic Job/Step building blocks
│           └── watches/          one package per exercise (screaming architecture)
├── radar-scout/                 Python Lambda — performs the Scan, saves Signals to DynamoDB
│   └── src/
│       ├── core/                 Scout interface + Signal model
│       ├── watches/              one package per exercise
│       └── handler.py            Lambda entrypoint
├── radar-console/                React frontend (Vite) — dynamic Watch form
│   └── src/
└── radar-digest/                 Python report — generates the final Digest
    └── src/
```

**Principle:** the 6 exercises are NOT new projects. Each one adds a folder
under `watches/` in `radar-scout`, `Radar Insights`, and `radar-digest`,
implementing the common contract. `radar-console` uses a single dynamic form
whose fields change based on the Watch type.

## The 6 exercises (increasing order of complexity)

1. **GitHub trends** — simple official API, clean JSON. Sets up the
   Lambda → DynamoDB → EventBridge skeleton without noise.
2. **Jobs via API** (Adzuna/RemoteOK, NOT LinkedIn scraping) — same skeleton
   as #1, but already integrates the full Spring Batch MS + RDS.
3. **Price tracker** — richer business logic (compare history, detect
   drops).
4. **Weather + agricultural alerts** — numeric metrics + thresholds + alerts.
5. **Flights** — volatile data, reinforces hourly scheduling.
6. **SSL/domains** — the simplest domain; closes out with notifications
   (SNS/email) instead of just a report.

## Technical decisions made

- **LinkedIn scraping discarded** due to ToS/blocking risk — public APIs are
  used instead (Adzuna, RemoteOK, GitHub API, etc.).
- **Lambda trigger:** EventBridge Scheduled Rule (not Spring Batch calling the
  Lambda directly) — each component keeps a single clean responsibility.
- **Dual persistence:** DynamoDB for raw Signals (high write throughput,
  semi-structured data) + RDS PostgreSQL for the relational business model
  (`Watch`, `Insight`). `Signal` is **not** a JPA entity — it only exists in
  DynamoDB; `Radar Insights` reads it through the DynamoDB client, it never
  persists it in Postgres.
- **Python 3.12** across all Python modules (matches the official AWS Lambda
  runtime, avoids incompatibilities between modules).
- **React with Vite** (not Create React App, deprecated) + **ESLint**
  (Vite's default config; Oxlint adds no benefit in a single module).

### DynamoDB schema — `signals` table

| Attribute | Type | Role |
|---|---|---|
| `watch_id` | String | Partition key |
| `captured_at` | String (ISO-8601 UTC, e.g. `2026-07-21T14:32:00Z`) | Sort key — ISO format sorts lexicographically the same as chronologically |
| `source` | String | e.g. `github_trends` |
| `payload` | Map (native DynamoDB type) | raw captured data — maps 1:1 to Python's `dict` and Java's `Map<String,Object>`, no manual JSON-string serialization |

Matches the Python `Signal` dataclass field-for-field (`watch_id`, `source`,
`captured_at`, `payload`). No separate id attribute — the natural key
(`watch_id` + `captured_at`) is sufficient, since scheduled scans for a given
watch don't overlap at that resolution.

### Spring Boot starters (`Radar Insights`)

- `spring-boot-starter`, `spring-boot-starter-batch`, `spring-boot-starter-web`
- `spring-boot-starter-data-jpa` + `postgresql` driver
- `spring-cloud-aws-starter-dynamodb`, `spring-cloud-aws-starter` (pending —
  needed once the Reader that reads Signals from DynamoDB is built)
- `spring-boot-starter-validation`
- `spring-boot-starter-actuator`
- Testing: `spring-boot-starter-test`, `spring-batch-test`
- Dropped (no justification yet): Spring Security, Spring Cloud
  Config/Eureka.

## Current status

- [x] Module structure created in IntelliJ (Java/Maven, 2x Python/uv,
  React/Vite)
- [x] Common `Scout` contract (Python) — interface + `Signal` model
- [x] JPA entities `Watch`, `Insight` (+ Spring Data repositories)
- [ ] DynamoDB dependency + Signal Reader in `Radar Insights`
- [ ] First Spring Batch Job (Reader/Processor/Writer) for `github_trends`
- [ ] Dynamic form in `radar-console`

## Working method

Built in small increments, Socratic style: a slice is defined, reviewed,
approved, then the next one starts. No progress on multiple fronts at once.
