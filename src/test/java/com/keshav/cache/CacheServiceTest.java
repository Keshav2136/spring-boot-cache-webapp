package com.keshav.cache;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CacheServiceTest {
    @Test void putGetAndStats() {
        CacheService cache = new CacheService(10, 300);
        long now = 1_000_000L;
        cache.putAt("a", "1", 60L, now);
        assertEquals("1", cache.getAt("a", now).orElseThrow().value());
        assertTrue(cache.getAt("missing", now).isEmpty());
        assertEquals(1, cache.statsAt(now).hits());
        assertEquals(1, cache.statsAt(now).misses());
    }
    @Test void entriesExpireAfterTtl() {
        CacheService cache = new CacheService(10, 300);
        long now = 2_000_000L;
        cache.putAt("short", "x", 5L, now);
        assertTrue(cache.getAt("short", now + 4_000).isPresent());
        assertTrue(cache.getAt("short", now + 6_000).isEmpty());
        assertEquals(1, cache.statsAt(now).expirations());
    }
    @Test void leastRecentlyUsedIsEvicted() {
        CacheService cache = new CacheService(2, 300);
        long now = 3_000_000L;
        cache.putAt("a", "1", 60L, now);
        cache.putAt("b", "2", 60L, now);
        cache.getAt("a", now); // a is now most recently used, b is LRU
        cache.putAt("c", "3", 60L, now);
        assertTrue(cache.getAt("a", now).isPresent());
        assertTrue(cache.getAt("b", now).isEmpty());
        assertTrue(cache.getAt("c", now).isPresent());
        assertEquals(1, cache.statsAt(now).evictions());
        assertEquals(2, cache.statsAt(now).size());
    }
    @Test void overwriteDeleteAndClear() {
        CacheService cache = new CacheService(10, 300);
        long now = 4_000_000L;
        cache.putAt("k", "old", 60L, now);
        cache.putAt("k", "new", 60L, now);
        assertEquals("new", cache.getAt("k", now).orElseThrow().value());
        assertTrue(cache.delete("k"));
        assertFalse(cache.delete("k"));
        cache.putAt("x", "1", 60L, now);
        cache.clear();
        assertEquals(0, cache.statsAt(now).size());
    }
}
