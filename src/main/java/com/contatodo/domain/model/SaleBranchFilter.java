package com.contatodo.domain.model;

/**
 * Branch scope applied when reading sales.
 *
 * <ul>
 *   <li>{@code ALL}: no branch restriction; matches sales with and without branch.</li>
 *   <li>{@code BRANCH}: matches only sales stamped with {@code branchOid}.</li>
 *   <li>{@code WITHOUT_BRANCH}: matches only sales with no branch assigned (null or
 *   missing {@code branchOid}), such as sales created before branch tracking.</li>
 * </ul>
 *
 * <p>Immutable value object suitable for cache keys.</p>
 *
 * @param kind Branch scope kind, defaults to {@code ALL} when null.
 * @param branchOid Branch identifier when {@code kind} is {@code BRANCH}, otherwise null.
 */
public record SaleBranchFilter(Kind kind, String branchOid) {

    /**
     * Kind of branch scope.
     */
    public enum Kind {
        ALL,
        BRANCH,
        WITHOUT_BRANCH
    }

    /**
     * Normalizes the scope so branch filters always carry a non-blank trimmed
     * identifier and non-branch scopes never carry one.
     *
     * @param kind Raw scope kind.
     * @param branchOid Raw branch identifier.
     */
    public SaleBranchFilter {
        String trimmedBranch = branchOid != null ? branchOid.trim() : "";
        if (kind == Kind.WITHOUT_BRANCH) {
            branchOid = null;
        } else if (kind == Kind.BRANCH && !trimmedBranch.isEmpty()) {
            branchOid = trimmedBranch;
        } else {
            kind = Kind.ALL;
            branchOid = null;
        }
    }

    /**
     * Creates a filter with no branch restriction.
     *
     * @return Filter matching all sales of the company.
     */
    public static SaleBranchFilter all() {
        return new SaleBranchFilter(Kind.ALL, null);
    }

    /**
     * Creates a filter for sales that have no branch assigned.
     *
     * @return Filter matching only branchless sales.
     */
    public static SaleBranchFilter withoutBranch() {
        return new SaleBranchFilter(Kind.WITHOUT_BRANCH, null);
    }

    /**
     * Creates a filter for a specific branch, falling back to {@link #all()}
     * when the identifier is null or blank.
     *
     * @param branchOid Branch identifier, may be null or blank.
     * @return Branch-scoped filter or all-branches filter.
     */
    public static SaleBranchFilter byBranch(String branchOid) {
        return new SaleBranchFilter(Kind.BRANCH, branchOid);
    }
}
