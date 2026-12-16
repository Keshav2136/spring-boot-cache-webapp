# Cache API (Spring Boot)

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
restarts. No authentication.
