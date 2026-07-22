# job-learning-lab

A learning project for watching external sources over time (GitHub trends,
job listings, prices, weather, flights, SSL/domain expiry) and turning what
changed into insights and reports.

## Modules

| Module | Stack | Role |
|---|---|---|
| `radar-scout` | Python / Lambda | Scans a source, saves raw Signals to DynamoDB |
| `Radar Insights` | Java / Spring Batch | Reads Signals, produces Insights, persists to PostgreSQL |
| `radar-console` | React / Vite | Dynamic form to configure Watches |
| `radar-digest` | Python | Builds the final report from Insights |

Each of the 6 exercises is a new implementation of the same `Watch → Scan →
Signal → Insight → Digest` contract, not a separate project.

See [`docs/ARCHITECTURE.en.md`](docs/ARCHITECTURE.en.md) for the full design
(domain language, module layout, technical decisions, and current status).
