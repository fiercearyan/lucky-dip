# Lucky Dip — demo

A small, single-service implementation of the **Lucky Dip** draw system from the
HLD/LLD diagrams. Spring Boot 4.1 (Java 21), backed by MongoDB.

Everything the HLD splits across infrastructure (Kafka queue, Redis cache,
external SMS provider) is collapsed into one Spring Boot app so it runs locally
with nothing but MongoDB:

| HLD component        | Here                                                        |
|----------------------|-------------------------------------------------------------|
| API gateway          | `web/*Controller` (validation; auth/rate-limit out of scope)|
| Ingestion queue      | direct call (no Kafka needed at this scale)                 |
| Entry processor      | `IngestionService` — hash → validate → dedup → persist      |
| Draw engine          | `DrawService` + `WinnerSelector` — exclude → sample winners+buffer → promote |
| Scheduler            | `@Scheduled` sweep in `PaymentService`                      |
| Notify + payment     | `NotificationService` + `PaymentService`                    |
| Shared database      | MongoDB (`draws`, `entries`, `winners`)                     |
| Cache (dedup keys)   | `DedupStore` (Mongo-backed; swap in Redis behind the iface) |

## How it works

1. **Ingest** — the raw Aadhaar is SHA-256 hashed (never stored raw), validated
   (12 digits, draw open), checked against the cooldown, then deduped. A unique
   Mongo index on `(aadhaarHash, drawId)` makes "one entry per person per draw"
   race-proof.
2. **Draw** — `DrawService` filters out recent (paid) winners, then streams the
   eligible entries through a `WinnerSelector` (**reservoir sampling** —
   single-pass, constant memory) and draws `winner-count` winners plus a
   `buffer-size` standby buffer in one pass. Winners are saved `PENDING` and
   invited; standbys are saved `STANDBY` and wait, ranked by draw order.
3. **Pay** — the link carries a signed, time-limited HMAC token. Verifying it
   marks the winner `PAID`; the draw closes once every slot is resolved.
4. **Expiry / promotion** — a scheduled sweep forfeits winners who didn't pay in
   time and promotes the next standby from the buffer (lowest rank first),
   inviting them in the forfeiter's place.

## Prerequisites

- Java 21 (`java -version`)
- MongoDB Community (`brew install mongodb-community`)

## 1. Start MongoDB

```bash
mongod --config /opt/homebrew/etc/mongod.conf --fork   # listens on localhost:27017
# stop with: pkill -f "mongod --config"
```

## 2. Run the app

```bash
./mvnw spring-boot:run
# override the DB if needed:
MONGODB_URI=mongodb://localhost:27017/brahma ./mvnw spring-boot:run
```

To watch expiry/re-allocation without waiting 24h, shorten the windows:

```bash
java -jar target/demo-0.0.1-SNAPSHOT.jar \
  --brahma.draw.payment-window=8s --brahma.draw.sweep-interval=3s
```

## 3. Try it

```bash
# open draw 1
curl -X POST localhost:8080/api/draws/1

# add entries (12-digit Aadhaars)
curl -X POST localhost:8080/api/entries -H 'Content-Type: application/json' \
  -d '{"aadhaar":"111111111111","drawId":1}'

# run the draw -> returns the PENDING winners and logs a payment link for each
curl -X POST localhost:8080/api/draws/1/run

# confirm payment (grab the link from the app log)
curl "http://localhost:8080/api/payments/verify?token=<token>"

# list a draw's winners
curl localhost:8080/api/draws/1/winners
```

## Endpoints

| Method | Path                          | Description                                  |
|--------|-------------------------------|----------------------------------------------|
| POST   | `/api/draws/{drawId}`         | Open a draw (idempotent)                     |
| POST   | `/api/entries`                | Submit an entry `{aadhaar, drawId}`          |
| POST   | `/api/draws/{drawId}/run`     | Run the draw: pick winners + standby buffer  |
| GET    | `/api/draws/{drawId}/winners` | All candidates: winners + standby buffer     |
| GET    | `/api/payments/verify?token=` | Confirm payment via signed token             |
| POST   | `/api/admin/sweep`            | Manually trigger the expiry sweep            |
| GET    | `/actuator/health`            | Health incl. Mongo                           |

## Config (`brahma.draw.*` in `application.properties`)

| Key               | Meaning                                             | Default |
|-------------------|-----------------------------------------------------|---------|
| `cooldown-window` | # of recent paid winners excluded from new draws    | `5`     |
| `winner-count`    | winners each draw invites (the prize slots)         | `10`    |
| `buffer-size`     | standbys pre-selected behind the winners            | `30`    |
| `payment-window`  | time a winner has to pay before forfeiting          | `24h`   |
| `sweep-interval`  | how often the expiry sweep runs                     | `30s`   |
| `token-secret`    | HMAC secret for payment tokens (**override in prod**)| `dev-…` |
| `base-url`        | base URL for building payment links                 | `http://localhost:8080` |
