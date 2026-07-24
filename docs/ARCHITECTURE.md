# radar-lab — Arquitectura y Decisiones

## Propósito

Proyecto de aprendizaje: vigilar fuentes externas, capturar cambios en el tiempo,
generar hallazgos y reportes. La arquitectura es genérica; cada caso de uso
(GitHub trends, ofertas de trabajo, precios, clima, vuelos, SSL) es una
implementación distinta del mismo contrato, no un proyecto aparte.

## Lenguaje ubicuo (dominio)

| Término | Significado |
|---|---|
| **Watch** | Configuración del usuario — qué se quiere vigilar y con qué filtros |
| **Scan** | El acto de ir a buscar nuevas señales en la fuente externa |
| **Signal** | El dato crudo capturado en un scan |
| **Insight** | Resultado procesado — tendencia, alerta, delta relevante |
| **Digest** | Reporte final que consume el usuario |

## Estructura de módulos (monorepo)

```
job-learning-lab/
├── docs/
│   └── ARCHITECTURE.md         (este archivo)
├── Radar Insights/              MS Spring Batch — orquesta, persiste, expone API
│   └── src/main/java/.../
│       ├── domain/               Watch, Insight (entidades JPA)
│       ├── repository/           repositorios Spring Data JPA
│       └── batch/
│           ├── common/           Job/Step genéricos reutilizables
│           └── watches/          un paquete por ejercicio (screaming architecture)
├── radar-scout/                 Lambda Python — hace el Scan, guarda Signals en DynamoDB
│   └── src/
│       ├── core/                 interfaz Scout + modelo Signal
│       ├── watches/              un paquete por ejercicio
│       └── handler.py            entrypoint Lambda
├── radar-console/                Frontend React (Vite) — formulario dinámico de Watches
│   └── src/
└── radar-digest/                 Reporte Python — genera el Digest final
    └── src/
```

**Principio:** los 6 ejercicios NO son proyectos nuevos. Cada uno agrega una
carpeta bajo `watches/` en `radar-scout`, `Radar Insights` y `radar-digest`,
implementando el contrato común. `radar-console` usa un solo formulario dinámico
que cambia sus campos según el tipo de Watch.

## Los 6 ejercicios (orden de complejidad creciente)

1. **GitHub trends** — API oficial simple, JSON limpio. Asienta el esqueleto
   Lambda → DynamoDB → EventBridge sin ruido.
2. **Jobs vía API** (Adzuna/RemoteOK, NO scraping de LinkedIn) — mismo esqueleto
   del #1, pero ya integra el MS Spring Batch + RDS completo.
3. **Price tracker** — lógica de negocio más rica (comparar histórico, detectar
   bajadas).
4. **Clima + alertas agrícolas** — métricas numéricas + umbrales + alertas.
5. **Vuelos** — datos volátiles, refuerza el scheduling cada hora.
6. **SSL/dominios** — el más simple de dominio; se cierra con notificaciones
   (SNS/email) en vez de solo reporte.

## Decisiones técnicas tomadas

- **LinkedIn scraping descartado** por riesgo de ToS/bloqueo — se usan APIs
  públicas en su lugar (Adzuna, RemoteOK, GitHub API, etc.).
- **Trigger del Lambda:** EventBridge Scheduled Rule (no Spring Batch llamando
  al Lambda directamente) — cada componente mantiene una responsabilidad limpia.
- **Persistencia dual:** DynamoDB para Signals crudos (alta escritura, datos
  semi-estructurados) + RDS PostgreSQL para el modelo relacional de negocio
  (Watch, Insight). `Signal` **no** es entidad JPA — vive solo en DynamoDB;
  `Radar Insights` lo lee vía el cliente DynamoDB, nunca lo persiste en
  Postgres.
- **Python 3.12** en todos los módulos Python (compatible con runtime oficial
  de AWS Lambda, evita incompatibilidades entre módulos).
- **React con Vite** (no Create React App, deprecado) + **ESLint** (config por
  defecto de Vite; Oxlint no aporta ventaja en un módulo único).

### Esquema DynamoDB — tabla `signals`

| Atributo | Tipo | Rol |
|---|---|---|
| `watch_id` | String | Partition key |
| `captured_at` | String (ISO-8601 UTC, ej. `2026-07-21T14:32:00Z`) | Sort key — el formato ISO ordena lexicográficamente igual que en el tiempo |
| `source` | String | ej. `github_trends` |
| `payload` | Map (tipo nativo de DynamoDB) | dato crudo capturado — mapea 1:1 con el `dict` de Python y con `Map<String,Object>` en Java, sin serializar a JSON string manualmente |

Coincide campo a campo con el `Signal` de Python (`watch_id`, `source`,
`captured_at`, `payload`). Sin id separado — la clave natural
(`watch_id` + `captured_at`) alcanza, ya que los scans agendados de un mismo
watch no se solapan a esa resolución.

### Starters de Spring Boot (`Radar Insights`)

- `spring-boot-starter`, `spring-boot-starter-batch`, `spring-boot-starter-web`
- `spring-boot-starter-data-jpa` + driver `postgresql`
- `spring-cloud-aws-starter-dynamodb`, `spring-cloud-aws-starter` (pendiente —
  se suma cuando se construya el Reader que lee Signals desde DynamoDB)
- `spring-boot-starter-validation`
- `spring-boot-starter-actuator`
- Testing: `spring-boot-starter-test`, `spring-batch-test`
- Descartados (sin justificación aún): Spring Security, Spring Cloud
  Config/Eureka.

## Estado actual

- [x] Estructura de módulos creada en IntelliJ (Java/Maven, 2x Python/uv,
  React/Vite)
- [x] Contrato común `Scout` (Python) — interfaz + modelo `Signal`
- [x] Entidades JPA `Watch`, `Insight` (+ repositorios Spring Data)
- [x] Dependencia DynamoDB + Reader de Signals en `Radar Insights`
  (`batch/common/SignalRecord`, `SignalRecordMapper`)
- [x] Primer Job de Spring Batch (Reader/Processor/Writer) para `github_trends`
  (`batch/watches/githubtrends/GithubTrendsJobConfig`, con tests)
- [x] API REST de `Watch`/`Insight` (`web/watch`, `web/insight`) para que
  `radar-console` consuma
- [ ] Formulario dinámico en `radar-console`
- [ ] Scheduling/trigger del Job de `github_trends` (queda fuera del tramo
  actual — ver Javadoc de `GithubTrendsJobConfig`)

## Metodología de trabajo

Construcción por tramos pequeños, estilo socrático: se define un tramo, se
revisa, se aprueba, se avanza al siguiente. No se avanza en varios frentes a
la vez.