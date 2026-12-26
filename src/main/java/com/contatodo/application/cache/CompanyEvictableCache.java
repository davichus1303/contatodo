package com.contatodo.application.cache;

/**
 * Cache that can invalidate every entry of a single company.
 *
 * <p>Implementations must only remove the entries whose
 * {@link CompanyCacheKey} belongs to the given company, keeping the cached
 * data of the other companies untouched.</p>
 */
public interface CompanyEvictableCache {

    /**
     * Removes every entry belonging to the given company.
     *
     * @param companyOid Company to invalidate, {@code null} invalidates the
     *                   root context entries.
     */
    void evictByCompany(String companyOid);
}
