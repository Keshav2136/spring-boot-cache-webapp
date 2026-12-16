package com.keshav.cache;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class CacheService {
    public record Entry(String key, String value, long ttlSecondsRemaining) {}
    public record Stats(int size, int maxEntries, long hits, long misses,
                        long evictions, long expirations) {}

    private record Stored(String value, long expiresAtMillis) {}

    private final int maxEntries;
    private final long defaultTtlSeconds;
    // accessOrder=true makes iteration order least-recently-used first.
    private final LinkedHashMap<String, Stored> store = new LinkedHashMap<>(16, 0.75f, true);
    private long hits, misses, evictions, expirations;

    public CacheService(@Value("${cache.max-entries:100}") int maxEntries,
                        @Value("${cache.default-ttl-seconds:300}") long defaultTtlSeconds) {
        if (maxEntries < 1) throw new IllegalArgumentException("maxEntries must be at least 1");
        this.maxEntries = maxEntries; this.defaultTtlSeconds = defaultTtlSeconds;
    }

    public synchronized Entry put(String key, String value, Long ttlSeconds) {
        return putAt(key, value, ttlSeconds, System.currentTimeMillis());
    }

    synchronized Entry putAt(String key, String value, Long ttlSeconds, long now) {
        long ttl = ttlSeconds == null ? defaultTtlSeconds : ttlSeconds;
        if (ttl < 1) throw new IllegalArgumentException("ttlSeconds must be at least 1");
        purgeExpired(now);
        store.put(key, new Stored(value, now + ttl * 1000L));
        while (store.size() > maxEntries) {
            String eldest = store.keySet().iterator().next();
            store.remove(eldest); evictions++;
        }
        return new Entry(key, value, ttl);
    }

    public synchronized Optional<Entry> get(String key) { return getAt(key, System.currentTimeMillis()); }

    synchronized Optional<Entry> getAt(String key, long now) {
        Stored stored = store.get(key); // also marks the entry recently used
        if (stored == null) { misses++; return Optional.empty(); }
        if (stored.expiresAtMillis() <= now) {
            store.remove(key); expirations++; misses++;
            return Optional.empty();
        }
        hits++;
        return Optional.of(new Entry(key, stored.value(),
            Math.max(0, (stored.expiresAtMillis() - now) / 1000L)));
    }

    public synchronized boolean delete(String key) { return store.remove(key) != null; }

    public synchronized void clear() { store.clear(); }

    public synchronized List<String> keys() {
        purgeExpired(System.currentTimeMillis());
        return List.copyOf(store.keySet());
    }

    public synchronized Stats stats() { return statsAt(System.currentTimeMillis()); }

    synchronized Stats statsAt(long now) {
        purgeExpired(now);
        return new Stats(store.size(), maxEntries, hits, misses, evictions, expirations);
    }

    private void purgeExpired(long now) {
        Iterator<Map.Entry<String, Stored>> it = store.entrySet().iterator();
        while (it.hasNext()) {
            if (it.next().getValue().expiresAtMillis() <= now) { it.remove(); expirations++; }
        }
    }
}
