# Sport Betting Settlement Service

Simulates sports betting event-outcome handling and bet settlement via **Kafka** (event outcomes) and **RocketMQ** (bet settlements).

---

## Flow

```
POST /api/event-outcomes
        │
        ▼
  Kafka "event-outcomes"        (keyed by eventId)
        │
        ▼
  EventOutcomeConsumer  ──▶  BetSettlementMatcher  (pure: PENDING bets for the event)
        │
        ▼
  RocketMQ "bet-settlements"   (one message per matched bet)
        │
        ▼
  BetSettlementConsumer ──▶  BetSettlementProcessor ──▶  bet.settle(winnerId)  ──▶  DB
```

A `correlationId` (`X-Correlation-Id` header on the HTTP request) is propagated as a Kafka header, then as a RocketMQ user property, then into SLF4J MDC on every consumer — so a single request traces end-to-end in the logs.

## Stack

- Java 21, Spring Boot 3.5.13, Maven
- spring-kafka, rocketmq-spring-boot-starter
- Spring Data JPA + H2 (in-memory)
- Lombok, records
- Spotless + Google Java Format
- JUnit 5 (unit), Cucumber + Testcontainers (BDD integration)

## Prerequisites

- JDK 21
- Maven 3.6+
- Docker Engine 20.10+ **or** Docker Desktop 4.0+ — required for the Compose v2 plugin (the commands below use `docker compose`, not the deprecated hyphenated `docker-compose`). Check with `docker compose version`.

## Run it

```bash
# 1. brokers
docker compose up -d

# 2. application
mvn spring-boot:run
```

By default the app binds to `http://localhost:8080`.

### Tear it down

```bash
docker compose down       # stop + remove containers and the default network
docker compose down -v    # ...also remove volumes (full reset)
docker compose stop       # just stop; keep them around to restart with `docker compose start`
```

### Inspect the bet table (before)

Bets are seeded at startup from `src/main/resources/data.sql`:

| id      | event_id | event_winner_id (pick) | bet_amount |
|---------|----------|------------------------|------------|
| bet-001 | evt-001  | team-a                 | 10.00      |
| bet-002 | evt-001  | team-b                 | 20.00      |
| bet-003 | evt-001  | team-a                 | 15.00      |
| bet-004 | evt-002  | team-x                 | 25.00      |

Open the H2 console at `http://localhost:8080/h2-console`:
- JDBC URL: `jdbc:h2:mem:bets`
- Username: `sa`, password: empty

Run:

```sql
SELECT * FROM bet;
```

All four rows should show `status = PENDING` and `settled_at = NULL`.

### Call the API

```bash
curl -i -X POST http://localhost:8080/api/event-outcomes \
  -H "Content-Type: application/json" \
  -H "X-Correlation-Id: demo-1" \
  -d '{"eventId":"evt-001","eventName":"Liverpool vs Arsenal","eventWinnerId":"team-a"}'
```

Response: `202 Accepted` and the same `X-Correlation-Id` echoed on the response.

### Verify status changes (after)

Re-run the same query in the H2 console:

```sql
SELECT id, event_id, event_winner_id, status, settled_at FROM bet;
```

After publishing winner `team-a` for `evt-001` you should see:

| id      | event_id | status   | settled_at |
|---------|----------|----------|------------|
| bet-001 | evt-001  | WON      | populated  |
| bet-002 | evt-001  | LOST     | populated  |
| bet-003 | evt-001  | WON      | populated  |
| bet-004 | evt-002  | PENDING  | NULL       |

Settlement is asynchronous — give it a second after the curl. If you don't see changes, tail `docker logs sbs-rocketmq-broker` and the application log; both consumers log per-bet activity tagged with the correlation id (`[demo-1]`).

## Testing

- Unit tests: `mvn test` (no Docker required)
- Full verify incl. BDD (needs Docker for Testcontainers-Kafka; RocketMQ is stubbed in tests per the brief):
  `mvn verify`

### BDD coverage

`src/test/resources/features/bet_settlement.feature` — one scenario exercising the full HTTP→Kafka→matcher→(stub) RocketMQ→DB path, asserting status transitions and correlation-id continuity.

## Project layout

```
src/main/java/com/sporty/betting/settlement
├── api/              REST controller + request DTO
├── services/         BetSettlementMatcher (pure), BetSettlementProcessor
├── domain/           Bet entity (settle() + isSettleableBy() behavior; Bet.Status nested)
├── messaging/
│   ├── event/        EventOutcomePublished, BetSettlementRequested (envelope records)
│   ├── kafka/        EventOutcomeProducer, EventOutcomeConsumer
│   └── rocketmq/     BetSettlementProducer, BetSettlementConsumer
├── observability/    CorrelationIdFilter
└── persistence/      BetRepository
```

## Production gaps (deliberate — out of scope for the 90-minute brief)

- **No retry / DLT wiring.** Kafka consumer errors surface with default Spring Kafka behaviour; no `DefaultErrorHandler` customisation, no dead-letter topic, no `@RetryableTopic`. RocketMQ's own broker-side retry ladder would apply at runtime but isn't exercised in tests.
- **No transactional guarantees across resources.** Each leg is independent; messages may be redelivered. Safety comes from **idempotent consumers** (`bet.isSettleableBy(...)` short-circuits re-processing).
- **No bet-creation API.** Bets are seeded via `data.sql`.
- **No schema registry.** Events use versioned envelope records (`messageId`, `occurredAt`, `schemaVersion`) to make schema evolution possible later.
- **RocketMQ is stubbed in BDD tests** (per the brief's explicit permission); production runs against a real broker via `docker compose`.
