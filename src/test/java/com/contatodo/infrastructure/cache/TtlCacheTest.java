package com.contatodo.infrastructure.cache;

import com.contatodo.application.cache.CompanyCacheKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TtlCacheTest {

    private static final Duration TTL = Duration.ofHours(1);

    private AtomicLong clock;
    private TtlCache cache;

    @BeforeEach
    void setUp() {
        clock = new AtomicLong(0);
        cache = new TtlCache("test", TTL, 10, clock::get);
    }

    @Test
    void storesAndReturnsTheValueOfAKey() {
        cache.put("key", "value");

        Cache.ValueWrapper wrapper = cache.get("key");

        assertNotNull(wrapper);
        assertEquals("value", wrapper.get());
    }

    @Test
    void missesWhenTheKeyWasNeverStored() {
        assertNull(cache.get("missing"));
    }

    @Test
    void entryExpiresOnceTheTimeToLiveIsReached() {
        cache.put("key", "value");

        clock.addAndGet(TTL.toNanos() - 1);
        assertNotNull(cache.get("key"));

        clock.addAndGet(1);
        assertNull(cache.get("key"));
    }

    @Test
    void expiredEntryIsDiscardedFromTheNativeMap() {
        cache.put("key", "value");
        clock.addAndGet(TTL.toNanos());

        assertNull(cache.get("key"));

        assertTrue(((java.util.Map<?, ?>) cache.getNativeCache()).isEmpty());
    }

    @Test
    void evictRemovesOnlyTheGivenKey() {
        cache.put("first", "a");
        cache.put("second", "b");

        cache.evict("first");

        assertNull(cache.get("first"));
        assertNotNull(cache.get("second"));
    }

    @Test
    void clearRemovesEveryEntry() {
        cache.put("first", "a");
        cache.put("second", "b");

        cache.clear();

        assertNull(cache.get("first"));
        assertNull(cache.get("second"));
    }

    @Test
    void putWithNullValueEvictsTheKey() {
        cache.put("key", "value");

        cache.put("key", null);

        assertNull(cache.get("key"));
    }

    @Test
    void evictByCompanyKeepsTheEntriesOfOtherCompanies() {
        cache.put(CompanyCacheKey.of("company-a", "page", 0), "a");
        cache.put(CompanyCacheKey.of("company-a", "page", 1), "a2");
        cache.put(CompanyCacheKey.of("company-b", "page", 0), "b");

        cache.evictByCompany("company-a");

        assertNull(cache.get(CompanyCacheKey.of("company-a", "page", 0)));
        assertNull(cache.get(CompanyCacheKey.of("company-a", "page", 1)));
        assertEquals("b", cache.get(CompanyCacheKey.of("company-b", "page", 0)).get());
    }

    @Test
    void evictByCompanyWithNullInvalidatesTheRootContextEntries() {
        cache.put(CompanyCacheKey.of(null, "page", 0), "root");
        cache.put(CompanyCacheKey.of("company-a", "page", 0), "a");

        cache.evictByCompany(null);

        assertNull(cache.get(CompanyCacheKey.of(null, "page", 0)));
        assertEquals("a", cache.get(CompanyCacheKey.of("company-a", "page", 0)).get());
    }

    @Test
    void capacityDropsTheEntryClosestToExpiryWhenTheLimitIsReached() {
        TtlCache bounded = new TtlCache("bounded", TTL, 2, clock::get);

        bounded.put("first", "a");
        clock.addAndGet(1);
        bounded.put("second", "b");
        clock.addAndGet(1);
        bounded.put("third", "c");

        assertNull(bounded.get("first"));
        assertNotNull(bounded.get("second"));
        assertNotNull(bounded.get("third"));
    }

    @Test
    void capacityRemovesExpiredEntriesBeforeLiveOnes() {
        TtlCache bounded = new TtlCache("bounded", TTL, 2, clock::get);

        bounded.put("old", "a");
        clock.addAndGet(TTL.toNanos());
        bounded.put("live-1", "b");
        bounded.put("live-2", "c");

        assertNull(bounded.get("old"));
        assertNotNull(bounded.get("live-1"));
        assertNotNull(bounded.get("live-2"));
    }

    @Test
    void getWithLoaderComputesAndCachesTheValue() {
        String first = cache.get("key", () -> "computed");
        String second = cache.get("key", () -> "other");

        assertEquals("computed", first);
        assertEquals("computed", second);
    }

    @Test
    void getWithTypeRejectsAnIncompatibleValue() {
        cache.put("key", 42);

        assertThrows(IllegalStateException.class, () -> cache.get("key", String.class));
    }

    @Test
    void getWithTypeCastsACompatibleValue() {
        cache.put("key", "value");

        assertEquals("value", cache.get("key", String.class));
        assertNull(cache.get("missing", String.class));
    }
}
