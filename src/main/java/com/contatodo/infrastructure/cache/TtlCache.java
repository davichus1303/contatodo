package com.contatodo.infrastructure.cache;

import com.contatodo.application.cache.CompanyCacheKey;
import com.contatodo.application.cache.CompanyEvictableCache;
import org.springframework.cache.Cache;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * In-memory cache whose entries expire a fixed time after being written.
 *
 * <p>The expiry is lazy: an expired entry is discarded the next time it is
 * read, so no background thread is needed. The number of entries is bounded;
 * when the limit is reached the expired entries are removed first and, if the
 * cache is still full, the entry closest to expiry is dropped.</p>
 */
public final class TtlCache implements Cache, CompanyEvictableCache {

    private static final Object NULL_KEY = new Object();

    private final String name;
    private final long ttlNanos;
    private final int maxEntries;
    private final LongSupplier nanoClock;
    private final ConcurrentHashMap<Object, Entry> entries = new ConcurrentHashMap<>();

    /**
     * Creates a cache.
     *
     * @param name Cache name.
     * @param ttl Time an entry stays valid after being written.
     * @param maxEntries Maximum number of entries kept.
     * @param nanoClock Monotonic clock used to measure the expiry.
     */
    TtlCache(String name, Duration ttl, int maxEntries, LongSupplier nanoClock) {
        this.name = Objects.requireNonNull(name, "name");
        this.ttlNanos = Objects.requireNonNull(ttl, "ttl").toNanos();
        this.maxEntries = Math.max(1, maxEntries);
        this.nanoClock = Objects.requireNonNull(nanoClock, "nanoClock");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getName() {
        return name;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Object getNativeCache() {
        return entries;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ValueWrapper get(Object key) {
        Object normalizedKey = normalize(key);
        Entry entry = entries.get(normalizedKey);
        if (entry == null) {
            return null;
        }
        if (entry.isExpired(nanoClock.getAsLong())) {
            entries.remove(normalizedKey, entry);
            return null;
        }
        return () -> entry.value;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @SuppressWarnings("unchecked")
    public <T> T get(Object key, Class<T> type) {
        ValueWrapper wrapper = get(key);
        if (wrapper == null) {
            return null;
        }
        Object value = wrapper.get();
        if (value != null && type != null && !type.isInstance(value)) {
            throw new IllegalStateException(
                    "Cached value is not of required type [" + type.getName() + "]: " + value);
        }
        return (T) value;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @SuppressWarnings("unchecked")
    public <T> T get(Object key, Callable<T> valueLoader) {
        ValueWrapper wrapper = get(key);
        if (wrapper != null && wrapper.get() != null) {
            return (T) wrapper.get();
        }

        T value;
        try {
            value = valueLoader.call();
        } catch (Exception exception) {
            throw new ValueRetrievalException(key, valueLoader, exception);
        }
        put(key, value);
        return value;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void put(Object key, Object value) {
        if (value == null) {
            evict(key);
            return;
        }

        long now = nanoClock.getAsLong();
        entries.put(normalize(key), new Entry(value, now + ttlNanos));
        enforceCapacity(now);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void evict(Object key) {
        entries.remove(normalize(key));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void clear() {
        entries.clear();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void evictByCompany(String companyOid) {
        entries.keySet().removeIf(key ->
                key instanceof CompanyCacheKey cacheKey
                        && Objects.equals(cacheKey.companyOid(), companyOid));
    }

    /**
     * Normalizes a null key into a non-null sentinel.
     *
     * @param key Raw key.
     * @return Key safe to use in the map.
     */
    private Object normalize(Object key) {
        return key != null ? key : NULL_KEY;
    }

    /**
     * Removes expired entries and, when the cache is still full, the entries
     * closest to expiry until the limit is respected.
     *
     * @param now Current monotonic time.
     */
    private void enforceCapacity(long now) {
        if (entries.size() <= maxEntries) {
            return;
        }

        entries.entrySet().removeIf(entry -> entry.getValue().isExpired(now));

        while (entries.size() > maxEntries) {
            Map.Entry<Object, Entry> eldest = null;
            for (Map.Entry<Object, Entry> candidate : entries.entrySet()) {
                if (eldest == null || candidate.getValue().expiresAtNanos < eldest.getValue().expiresAtNanos) {
                    eldest = candidate;
                }
            }
            if (eldest == null) {
                return;
            }
            entries.remove(eldest.getKey(), eldest.getValue());
        }
    }

    /**
     * Cached value together with its expiration time.
     */
    private static final class Entry {

        private final Object value;
        private final long expiresAtNanos;

        /**
         * Creates an entry.
         *
         * @param value Cached value.
         * @param expiresAtNanos Monotonic time at which the entry expires.
         */
        private Entry(Object value, long expiresAtNanos) {
            this.value = value;
            this.expiresAtNanos = expiresAtNanos;
        }

        /**
         * Checks whether the entry is no longer valid.
         *
         * @param now Current monotonic time.
         * @return True when the entry expired.
         */
        private boolean isExpired(long now) {
            return now - expiresAtNanos >= 0;
        }
    }
}
