package com.contatodo.infrastructure.cache;

import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

import java.time.Duration;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * Cache manager that creates {@link TtlCache} instances.
 *
 * <p>Every cache shares the same time to live but can define its own maximum
 * number of entries. Caches requested by name but not preconfigured are
 * created on demand with the default limit.</p>
 */
public final class TtlCacheManager implements CacheManager {

    private final ConcurrentHashMap<String, Cache> caches = new ConcurrentHashMap<>();
    private final Duration ttl;
    private final Map<String, Integer> maxEntriesPerCache;
    private final int defaultMaxEntries;
    private final LongSupplier nanoClock;

    /**
     * Creates a cache manager with the system monotonic clock.
     *
     * @param ttl Time an entry stays valid after being written.
     * @param maxEntriesPerCache Maximum entries of each preconfigured cache.
     * @param defaultMaxEntries Maximum entries of the caches created on demand.
     */
    public TtlCacheManager(Duration ttl, Map<String, Integer> maxEntriesPerCache, int defaultMaxEntries) {
        this(ttl, maxEntriesPerCache, defaultMaxEntries, System::nanoTime);
    }

    /**
     * Creates a cache manager with an explicit clock, used by the tests.
     *
     * @param ttl Time an entry stays valid after being written.
     * @param maxEntriesPerCache Maximum entries of each preconfigured cache.
     * @param defaultMaxEntries Maximum entries of the caches created on demand.
     * @param nanoClock Monotonic clock used to measure the expiry.
     */
    TtlCacheManager(
            Duration ttl,
            Map<String, Integer> maxEntriesPerCache,
            int defaultMaxEntries,
            LongSupplier nanoClock
    ) {
        this.ttl = Objects.requireNonNull(ttl, "ttl");
        this.maxEntriesPerCache = Map.copyOf(maxEntriesPerCache);
        this.defaultMaxEntries = Math.max(1, defaultMaxEntries);
        this.nanoClock = Objects.requireNonNull(nanoClock, "nanoClock");

        this.maxEntriesPerCache.forEach((name, maxEntries) ->
                caches.put(name, new TtlCache(name, ttl, maxEntries, nanoClock)));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Cache getCache(String name) {
        if (name == null) {
            return null;
        }
        return caches.computeIfAbsent(name, cacheName -> new TtlCache(
                cacheName,
                ttl,
                maxEntriesPerCache.getOrDefault(cacheName, defaultMaxEntries),
                nanoClock
        ));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Collection<String> getCacheNames() {
        return Set.copyOf(caches.keySet());
    }
}
