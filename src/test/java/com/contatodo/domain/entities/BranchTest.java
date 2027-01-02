package com.contatodo.domain.entities;

import com.contatodo.domain.exception.InvalidEntityStateException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link Branch} invariants and transitions.
 */
class BranchTest {

    private Branch validBranch() {
        LocalDateTime createdDate = LocalDateTime.of(2024, 1, 1, 10, 0);
        return Branch.builder()
                .id("b-1")
                .name("Downtown")
                .ubication("Main street 100")
                .phoneNumber("555-0100")
                .companyOid("company-1")
                .createdDate(createdDate)
                .updatedDate(createdDate)
                .byUserOid("user-1")
                .isDelete(false)
                .isActive(true)
                .build();
    }

    @Test
    void buildsWithAllAttributes() {
        Branch branch = validBranch();

        assertEquals("b-1", branch.getId());
        assertEquals("Downtown", branch.getName());
        assertEquals("Main street 100", branch.getUbication());
        assertEquals("555-0100", branch.getPhoneNumber());
        assertEquals("company-1", branch.getCompanyOid());
        assertEquals(LocalDateTime.of(2024, 1, 1, 10, 0), branch.getCreatedDate());
        assertEquals("user-1", branch.getByUserOid());
        assertFalse(branch.getIsDelete());
        assertTrue(branch.getIsActive());
    }

    @Test
    void rejectsMissingName() {
        assertThrows(InvalidEntityStateException.class, () -> Branch.builder()
                .name(" ")
                .build());
    }

    @Test
    void allowsMissingOptionalFields() {
        Branch branch = Branch.builder()
                .name("Downtown")
                .build();

        assertNull(branch.getUbication());
        assertNull(branch.getPhoneNumber());
        assertNull(branch.getCompanyOid());
        assertNull(branch.getIsDelete());
        assertNull(branch.getIsActive());
    }

    @Test
    void markDeletedSetsTheDeleteFlagAndRefreshesTheUpdateDate() {
        Branch branch = validBranch();

        Branch deleted = branch.markDeleted();

        assertEquals("b-1", deleted.getId());
        assertEquals("Downtown", deleted.getName());
        assertEquals("Main street 100", deleted.getUbication());
        assertEquals("555-0100", deleted.getPhoneNumber());
        assertEquals("company-1", deleted.getCompanyOid());
        assertEquals(branch.getCreatedDate(), deleted.getCreatedDate());
        assertEquals("user-1", deleted.getByUserOid());
        assertTrue(deleted.getIsDelete());
        assertFalse(deleted.getIsActive());
        assertTrue(deleted.getUpdatedDate().isAfter(branch.getUpdatedDate()));
    }
}
