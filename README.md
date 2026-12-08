# Fleet Utilization Service

REST API that manages heavy construction / mining assets (excavators, wheel loaders, dozers, haul trucks)
and tracks how much they are used on each site.

## Tech stack

| Area | Technology |
|------|------------|
| Runtime | Java 21, Spring Boot 4.2 (Spring MVC, virtual threads) |
| Persistence | PostgreSQL (Amazon RDS in production), Flyway, jOOQ (code generated from the Flyway scripts) |
| AWS | Amazon SQS (utilization events), Amazon S3 (CSV reports), AWS SDK for Java v2 |
| Tests | JUnit 5, Mockito, Spring Boot test slices, Testcontainers (PostgreSQL, LocalStack) |

## Domain

- **Site** – a mine, quarry or construction project where assets operate. Each site has a maximum asset capacity.
- **Asset** – a machine identified by its manufacturer serial number. Tracks status, current site, hourly rate and total engine hours.
- **Utilization record** – one operating session of an asset (start/end, idle minutes, fuel used, operator).
- **Asset transfer** – audit trail of an asset moving between sites.

## API

| Method | Path | Description |
|--------|------|-------------|
| `GET` | `/api/assets` | List all assets |
| `GET` | `/api/assets/search?q=&sortBy=&direction=` | Search assets by model / serial number |
| `GET` | `/api/assets/{id}` | Get one asset |
| `POST` | `/api/assets` | Register an asset |
| `POST` | `/api/assets/bulk` | Bulk import assets from the dealer system |
| `PUT` | `/api/assets/{id}` | Update an asset |
| `DELETE` | `/api/assets/{id}` | Delete an asset |
| `POST` | `/api/assets/{id}/transfer` | Move an asset to another site |
| `POST` | `/api/assets/{id}/utilization` | Record an operating session (publishes an SQS event) |
| `POST` | `/api/assets/{id}/utilization/batch` | Import a shift log from the telematics gateway |
| `GET` | `/api/assets/{id}/utilization/summary?from=&to=` | Utilization %, engine hours and operating cost for a period |
| `GET` | `/api/fleet/summary` | Engine hours and fuel per site |
| `POST` | `/api/reports/sites/{siteId}` | Generate a CSV report for a site, upload it to S3 and return a download link |

Example:

```bash
curl -X POST localhost:8080/api/assets -H 'Content-Type: application/json' -d '{
  "serialNumber": "NX336-0001", "model": "NX-336", "manufacturer": "Northfield Machinery",
  "assetType": "EXCAVATOR", "siteId": 1, "hourlyRate": 145.5 }'

curl -X POST localhost:8080/api/assets/1/utilization -H 'Content-Type: application/json' -d '{
  "operatorName": "J. Doe", "startedAt": "2026-03-02T06:00:00", "endedAt": "2026-03-02T14:00:00",
  "idleMinutes": 35, "fuelUsedLiters": 212.4 }'

curl "localhost:8080/api/assets/1/utilization/summary?from=2026-03-02T00:00:00&to=2026-03-03T00:00:00"
```

## Running locally

Requirements: JDK 21 and Docker.

```bash
docker compose up -d                                        # PostgreSQL + LocalStack (S3, SQS)
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

## Building and testing

```bash
./mvnw test      # unit tests
./mvnw verify    # unit + integration tests (*IT, Testcontainers - Docker required)
```

The jOOQ classes are generated during `generate-sources` from `src/main/resources/db/migration`,
so no database is needed to compile.

---

## Interview exercise

You have just joined the team that owns this service. It works and the build is green, but the team
lead asked you to review it before it gets more traffic and more features.

Walk us through the codebase and tell us:

1. What would you raise in a code review, and how severe is each finding?
2. Which problems would you fix first, and how?
3. What would you change in the design if this service had to handle 10x the assets and multiple instances?

There is no single correct answer – we are interested in how you reason about trade-offs.
