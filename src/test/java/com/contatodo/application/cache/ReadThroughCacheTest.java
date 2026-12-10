package com.contatodo.application.cache;

import com.contatodo.infrastructure.cache.TtlCacheManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ReadThroughCacheTest {

    private static final String CACHE_NAME = "testCache";

    private ReadThroughCache cache;
    private AtomicInteger loads;

    @BeforeEach
    void setUp() {
        cache = new ReadThroughCache(new TtlCacheManager(
                Duration.ofHours(1),
                Map.of(CACHE_NAME, 10),
                10
        ));
        loads = new AtomicInteger();
    }

    @Test
    void missLoadsTheValueAndHitReusesIt() {
        CompanyCacheKey key = CompanyCacheKey.of("company-a", "page", 0);

        String first = cache.get(CACHE_NAME, key, () -> {
            loads.incrementAndGet();
            return "loaded";
        });
        String second = cache.get(CACHE_NAME, key, () -> {
            loads.incrementAndGet();
            return "reloaded";
        });

        assertEquals("loaded", first);
        assertEquals("loaded", second);
        assertEquals(1, loads.get());
    }

    @Test
    void differentCompaniesUseIndependentEntries() {
        String companyA = cache.get(CACHE_NAME, CompanyCacheKey.of("company-a", 0), () -> "a");
        String companyB = cache.get(CACHE_NAME, CompanyCacheKey.of("company-b", 0), () -> "b");

        assertEquals("a", companyA);
        assertEquals("b", companyB);
    }

    @Test
    void evictForcesTheNextReadToLoadAgain() {
        CompanyCacheKey key = CompanyCacheKey.of("company-a", 0);

        cache.get(CACHE_NAME, key, () -> "first");
        cache.evict(CACHE_NAME, key);
        String afterEvict = cache.get(CACHE_NAME, key, () -> "second");

        assertEquals("second", afterEvict);
    }

    @Test
    void evictCompanyOnlyInvalidatesTheGivenCompany() {
        CompanyCacheKey companyA = CompanyCacheKey.of("company-a", 0);
        CompanyCacheKey companyB = CompanyCacheKey.of("company-b", 0);

        cache.get(CACHE_NAME, companyA, () -> "a");
        cache.get(CACHE_NAME, companyB, () -> "b");

        cache.evictCompany(CACHE_NAME, "company-a");

        assertEquals("a-reloaded", cache.get(CACHE_NAME, companyA, () -> "a-reloaded"));
        assertEquals("b", cache.get(CACHE_NAME, companyB, () -> "b-reloaded"));
    }

    @Test
    void evictCompanyFallsBackToClearWhenTheCacheCannotScopeByCompany() {
        ReadThroughCache plainCache = new ReadThroughCache(new ConcurrentMapCacheManager(CACHE_NAME));
        CompanyCacheKey companyA = CompanyCacheKey.of("company-a", 0);
        CompanyCacheKey companyB = CompanyCacheKey.of("company-b", 0);

        plainCache.get(CACHE_NAME, companyA, () -> "a");
        plainCache.get(CACHE_NAME, companyB, () -> "b");

        plainCache.evictCompany(CACHE_NAME, "company-a");

        assertEquals("a-reloaded", plainCache.get(CACHE_NAME, companyA, () -> "a-reloaded"));
        assertEquals("b-reloaded", plainCache.get(CACHE_NAME, companyB, () -> "b-reloaded"));
    }

    @Test
    void missingCacheNameLoadsWithoutFailing() {
        ReadThroughCache withoutCaches = new ReadThroughCache(new ConcurrentMapCacheManager());

        String value = withoutCaches.get("absent", CompanyCacheKey.of("company-a", 0), () -> "loaded");
        String withoutValue = withoutCaches.get("absent", CompanyCacheKey.of("company-b", 0), () -> null);

        assertEquals("loaded", value);
        assertNull(withoutValue);
    }
}
