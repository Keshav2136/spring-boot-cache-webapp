package com.keshav.cache;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
public class CacheController {
    private final CacheService service;
    public CacheController(CacheService service) { this.service = service; }

    public record PutRequest(@NotNull @Size(max = 10000) String value,
                             @Min(1) @Max(86400) Long ttlSeconds) {}

    @GetMapping("/healthz")
    public Map<String, Object> health() { return Map.of("status", "ok", "stats", service.stats()); }

    @PutMapping("/api/cache/{key}")
    public CacheService.Entry put(@PathVariable String key, @Valid @RequestBody PutRequest request) {
        return service.put(key, request.value(), request.ttlSeconds());
    }

    @GetMapping("/api/cache/{key}")
    public ResponseEntity<CacheService.Entry> get(@PathVariable String key) {
        return service.get(key).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @DeleteMapping("/api/cache/{key}")
    public ResponseEntity<Void> delete(@PathVariable String key) {
        return service.delete(key) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    @DeleteMapping("/api/cache")
    public ResponseEntity<Void> clear() { service.clear(); return ResponseEntity.noContent().build(); }

    @GetMapping("/api/cache")
    public Map<String, Object> keys() { return Map.of("keys", service.keys(), "stats", service.stats()); }

    @GetMapping("/api/cache/stats")
    public CacheService.Stats stats() { return service.stats(); }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }
}
