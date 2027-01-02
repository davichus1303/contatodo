package com.contatodo.domain.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Unit tests for {@link SaleBranchFilter}.
 */
class SaleBranchFilterTest {

    @Test
    void allHasAllKindAndNoBranch() {
        SaleBranchFilter filter = SaleBranchFilter.all();

        assertEquals(SaleBranchFilter.Kind.ALL, filter.kind());
        assertNull(filter.branchOid());
    }

    @Test
    void withoutBranchHasWithoutBranchKindAndNoBranch() {
        SaleBranchFilter filter = SaleBranchFilter.withoutBranch();

        assertEquals(SaleBranchFilter.Kind.WITHOUT_BRANCH, filter.kind());
        assertNull(filter.branchOid());
    }

    @Test
    void byBranchTrimsTheBranchIdentifier() {
        SaleBranchFilter filter = SaleBranchFilter.byBranch("  branch-1  ");

        assertEquals(SaleBranchFilter.Kind.BRANCH, filter.kind());
        assertEquals("branch-1", filter.branchOid());
    }

    @Test
    void byBranchFallsBackToAllWhenIdentifierIsNullOrBlank() {
        assertEquals(SaleBranchFilter.all(), SaleBranchFilter.byBranch(null));
        assertEquals(SaleBranchFilter.all(), SaleBranchFilter.byBranch("   "));
    }

    @Test
    void canonicalConstructorNormalizesInvalidCombinations() {
        assertEquals(SaleBranchFilter.all(), new SaleBranchFilter(null, "branch-1"));
        assertEquals(SaleBranchFilter.all(), new SaleBranchFilter(SaleBranchFilter.Kind.BRANCH, " "));
        assertEquals(SaleBranchFilter.withoutBranch(), new SaleBranchFilter(SaleBranchFilter.Kind.WITHOUT_BRANCH, "branch-1"));
    }

    @Test
    void equalsAndHashCodeAreValueBasedPerScope() {
        assertEquals(SaleBranchFilter.byBranch("branch-1"), new SaleBranchFilter(SaleBranchFilter.Kind.BRANCH, " branch-1 "));
        assertEquals(SaleBranchFilter.byBranch("branch-1").hashCode(), SaleBranchFilter.byBranch("branch-1").hashCode());
        assertEquals(3, java.util.Set.of(
                SaleBranchFilter.all(),
                SaleBranchFilter.withoutBranch(),
                SaleBranchFilter.byBranch("branch-1")
        ).size());
    }
}
