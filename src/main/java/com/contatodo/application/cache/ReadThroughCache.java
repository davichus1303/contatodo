package com.contatodo.application.cache;

import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

/**
 * Read-through cache used by the query services.
 *
 * <p>Wraps the configured {@link CacheManager} so a read is resolved from the
 * cache when present and recomputed otherwise. Writes invalidate the caches
 * they affect, either a single company or a single key, keeping the cached
 * pages consistent with the stored data.</p>
 */
@Component
public class ReadThroughCache {

    private final CacheManager cacheManager;

    /**
     * Creates a read-through cache.
     *
     * @param cacheManager Cache manager backing the reads.
     */
    public ReadThroughCache(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    /**
     * Returns the cached value of the key, computing and storing it on a miss.
     *
     * @param cacheName Cache to use.
     * @param key Company scoped key.
     * @param loader Computes the value when the cache has no valid entry.
     * @param <T> Cached value type.
     * @return Cached or freshly computed value.
     */
    @SuppressWarnings("unchecked")
    public <T> T get(String cacheName, CompanyCacheKey key, Supplier<T> loader) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache == null) {
            return loader.get();
        }

        Cache.ValueWrapper hit = cache.get(key);
        if (hit != null) {
            Object value = hit.get();
            if (value != null) {
                return (T) value;
            }
        }

        T value = loader.get();
        if (value != null) {
            cache.put(key, value);
        }
        return value;
    }

    /**
     * Removes a single key from a cache.
     *
     * @param cacheName Cache to update.
     * @param key Key to remove.
     */
    public void evict(String cacheName, Object key) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache != null) {
            cache.evict(key);
        }
    }

    /**
     * Invalidates every entry of a company in the given cache.
     *
     * <p>When the cache does not support company scoped invalidation it is
     * cleared entirely, which is always correct although less precise.</p>
     *
     * @param cacheName Cache to update.
     * @param companyOid Company to invalidate.
     */
    public void evictCompany(String cacheName, String companyOid) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache == null) {
            return;
        }
        if (cache instanceof CompanyEvictableCache companyCache) {
            companyCache.evictByCompany(companyOid);
        } else {
            cache.clear();
        }
    }
}
