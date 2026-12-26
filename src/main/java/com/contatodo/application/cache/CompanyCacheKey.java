package com.contatodo.application.cache;

import java.util.List;

/**
 * Cache key scoped to a company.
 *
 * <p>The company is kept apart from the query parameters so a company can be
 * invalidated as a whole without relying on string prefixes. Two keys are
 * equal when they belong to the same company and carry the same parameters.</p>
 *
 * @param companyOid Owning company, {@code null} for the root context.
 * @param parts Query parameters that identify the cached read.
 */
public record CompanyCacheKey(String companyOid, List<Object> parts) {

    /**
     * Copies the parameters so the key cannot change after creation.
     *
     * @param companyOid Owning company.
     * @param parts Query parameters.
     */
    public CompanyCacheKey {
        parts = List.copyOf(parts);
    }

    /**
     * Creates a key from the company and the query parameters.
     *
     * @param companyOid Owning company, may be {@code null}.
     * @param parts Query parameters, none of them may be {@code null}.
     * @return Cache key.
     */
    public static CompanyCacheKey of(String companyOid, Object... parts) {
        return new CompanyCacheKey(companyOid, List.of(parts));
    }
}
