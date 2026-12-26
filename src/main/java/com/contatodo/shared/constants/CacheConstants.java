package com.contatodo.shared.constants;

/**
 * Constants shared by the read caches of the application.
 */
public final class CacheConstants {

    /** Time a cached read stays valid before being recomputed. */
    public static final long CACHE_TTL_HOURS = 1;

    /** Maximum number of entries kept per cache to bound the memory used. */
    public static final int CACHE_MAX_ENTRIES = 500;

    private CacheConstants() {
    }
}
