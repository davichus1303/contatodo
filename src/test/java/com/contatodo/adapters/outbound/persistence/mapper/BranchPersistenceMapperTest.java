package com.contatodo.adapters.outbound.persistence.mapper;

import com.contatodo.adapters.outbound.persistence.document.BranchDocument;
import com.contatodo.domain.entities.Branch;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link BranchPersistenceMapper}.
 */
class BranchPersistenceMapperTest {

    private final BranchPersistenceMapper mapper = new BranchPersistenceMapper();

    @Test
    void toDocumentCopiesEveryField() {
        Branch branch = branch();

        BranchDocument document = mapper.toDocument(branch);

        assertEquals("b-1", document.getId());
        assertEquals("Downtown", document.getName());
        assertEquals("Main street 100", document.getUbication());
        assertEquals("555-0100", document.getPhoneNumber());
        assertEquals("company-1", document.getCompanyOid());
        assertEquals(branch.getCreatedDate(), document.getCreatedDate());
        assertEquals(branch.getUpdatedDate(), document.getUpdatedDate());
        assertEquals("user-1", document.getByUserOid());
        assertFalse(document.getIsDelete());
        assertTrue(document.getIsActive());
    }

    @Test
    void toEntityCopiesEveryField() {
        Branch branch = branch();
        BranchDocument document = mapper.toDocument(branch);

        Branch mapped = mapper.toEntity(document);

        assertEquals("b-1", mapped.getId());
        assertEquals("Downtown", mapped.getName());
        assertEquals("Main street 100", mapped.getUbication());
        assertEquals("555-0100", mapped.getPhoneNumber());
        assertEquals("company-1", mapped.getCompanyOid());
        assertEquals(branch.getCreatedDate(), mapped.getCreatedDate());
        assertEquals(branch.getUpdatedDate(), mapped.getUpdatedDate());
        assertEquals("user-1", mapped.getByUserOid());
        assertFalse(mapped.getIsDelete());
        assertTrue(mapped.getIsActive());
    }

    private Branch branch() {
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
}
