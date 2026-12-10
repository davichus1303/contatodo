package com.contatodo.infrastructure.config;

import com.contatodo.infrastructure.cache.TtlCacheManager;
import com.contatodo.shared.constants.AcquisitionConstants;
import com.contatodo.shared.constants.CacheConstants;
import com.contatodo.shared.constants.DealConstants;
import com.contatodo.shared.constants.ProductConstants;
import com.contatodo.shared.constants.SaleConstants;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.Map;

/**
 * Cache configuration for application modules.
 *
 * <p>Every cache keeps its entries for one hour and is invalidated on the
 * writes that affect it, so the hourly reset works as a safety net instead of
 * the only consistency mechanism.</p>
 */
@Configuration
@EnableCaching
public class CacheConfig {

    /**
     * Creates the cache manager used by the cached service operations.
     *
     * @return Cache manager.
     */
    @Bean
    public CacheManager cacheManager() {
        Map<String, Integer> maxEntries = Map.of(
                DealConstants.CACHE_DEALS_BY_COMPANY, CacheConstants.CACHE_MAX_ENTRIES,
                DealConstants.CACHE_ACTIVE_NOT_DELETED_DEALS_BY_COMPANY, CacheConstants.CACHE_MAX_ENTRIES,
                DealConstants.CACHE_DEAL_OFFERS_BY_PRODUCT, CacheConstants.CACHE_MAX_ENTRIES,
                AcquisitionConstants.CACHE_ACQUISITIONS_PAGE, CacheConstants.CACHE_MAX_ENTRIES,
                AcquisitionConstants.CACHE_ACQUISITIONS_SUMMARY, CacheConstants.CACHE_MAX_ENTRIES,
                SaleConstants.CACHE_SALES_HISTORY_PAGE, CacheConstants.CACHE_MAX_ENTRIES,
                SaleConstants.CACHE_SALES_HISTORY_SUMMARY, CacheConstants.CACHE_MAX_ENTRIES,
                ProductConstants.CACHE_PRODUCTS_PAGE, CacheConstants.CACHE_MAX_ENTRIES
        );

        return new TtlCacheManager(
                Duration.ofHours(CacheConstants.CACHE_TTL_HOURS),
                maxEntries,
                CacheConstants.CACHE_MAX_ENTRIES
        );
    }
}
