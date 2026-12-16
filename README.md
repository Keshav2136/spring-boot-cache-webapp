# Cache (Web + API)

Thread-safe in-memory LRU cache with per-entry TTL, exposed over REST.
Backed by an access-order `LinkedHashMap`: reading a key marks it recently
used, and when the cache is full the least-recently-used entry is evicted.
Expired entries are removed lazily on access and counted in stats.

## Run
Requires Java 21 and Maven.

```bash
mvn spring-boot:run
# listens on http://localhost:8088
```

Config in `application.properties`: `cache.max-entries` (default 100),
`cache.default-ttl-seconds` (default 300).

## Web UI
Thymeleaf dashboard at `GET /`: size/hits/misses/evictions/
expirations cards, put form (optional TTL), lookup form (counts as
a hit/miss and touches LRU order), key list with delete buttons and
clear-all. It uses the same in-memory `CacheService` as the REST
API (in-memory on purpose, see Postgres section). Run `mvn spring-boot:run`, then open http://localhost:8088/
in a browser. Like the API, the web UI has no auth and a restart
empties the cache (see limits below).

## Endpoints
| Method | Path | Description |
| --- | --- | --- |
| GET | `/healthz` | Health check and stats |
| PUT | `/api/cache/{key}` | Store a value, optional `ttlSeconds` |
| GET | `/api/cache/{key}` | Fetch a value (404 if missing/expired) |
| DELETE | `/api/cache/{key}` | Remove one key |
| DELETE | `/api/cache` | Clear everything |
| GET | `/api/cache` | Keys (LRU to MRU) plus stats |
| GET | `/api/cache/stats` | Size, hits, misses, evictions, expirations |

```bash
curl -X PUT localhost:8088/api/cache/user:42 -H 'Content-Type: application/json' \
  -d '{"value":"Keshav","ttlSeconds":60}'
curl localhost:8088/api/cache/user:42
curl localhost:8088/api/cache/stats
```

## Tests
```bash
mvn test
```

## Notes / limits
Values are strings and everything is in-memory on one instance: a restart
empties the cache and instances do not share state. That is fine for a
single-node service; use Redis when the cache must be shared or survive
restarts. Optional API-key auth for `/api/**` is available (below).

## PostgreSQL / Supabase (optional stub, honestly)

Cache entries stay in memory on purpose: a cache whose entries expire and evict by design gains nothing from a relational store on the hot path; every lookup would pay a database round-trip to avoid an in-memory map. The right shared
store when this must span instances or survive restarts is Redis (shared cache with native TTL/LRU eviction),
not PostgreSQL.

What is included, and what is not: `docker-compose.yml` has a Postgres
service behind the Compose `postgres` profile
(`docker compose --profile postgres up -d postgres`, localhost:15437,
db `cache_app`), and `application-postgres.properties` documents the
`SPRING_DATASOURCE_URL` / `SPRING_DATASOURCE_USERNAME` /
`SPRING_DATASOURCE_PASSWORD` env names. That is a config stub for a
possible future feature (e.g. persisting configuration or an audit
log); no code reads it today, activating the profile persists
nothing, and `mvn test` / the default run need no database. Supabase
would slot into that future feature the same way as any hosted
Postgres: convert its `DATABASE_URL`
(`postgresql://postgres.<project-ref>:<password>@aws-0-<region>.pooler.supabase.com:6543/postgres`)
to a JDBC URL
(`jdbc:postgresql://aws-0-<region>.pooler.supabase.com:6543/postgres?sslmode=require&prepareThreshold=0`,
username `postgres.<project-ref>`; 6543 is the transaction pooler,
hence `prepareThreshold=0`). Do not read that as current support.

## Optional API-key auth / JWT

Auth is off by default. Set `API_KEY` in the environment and every
`/api/**` request must then send header `X-API-Key: <value>`
(constant-time comparison in `ApiKeyAuthFilter`; missing/wrong key
gets `401`). Unset/blank `API_KEY` disables the check, which is how
local runs and tests work with no secret in the repo. Scope is honest:
`/healthz` and the Thymeleaf dashboard are not covered (a browser
cannot attach the header), so do not expose the dashboard publicly
without real auth in front of it.

JWT is not implemented here; an API key identifies a caller, not a
user. To add user auth, add
`spring-boot-starter-oauth2-resource-server`, set
`spring.security.oauth2.resourceserver.jwt.issuer-uri` from the
environment (for Supabase Auth:
`https://<project-ref>.supabase.co/auth/v1`, which publishes JWKS for
signature validation), require a valid `Authorization: Bearer <jwt>`
on `/api/**`, and authorize on its claims (`sub`, `aud`, `exp`, role).
Never validate tokens with the Supabase `service_role` key in app
code, and never ship that key to a client.
