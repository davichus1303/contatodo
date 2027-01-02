package com.contatodo.application.mapper;

import com.contatodo.application.dto.request.CreateBranchRequest;
import com.contatodo.application.dto.request.UpdateBranchRequest;
import com.contatodo.application.dto.response.BranchResponse;
import com.contatodo.domain.entities.Branch;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link BranchMapper}.
 */
class BranchMapperTest {

    private final BranchMapper mapper = new BranchMapper();

    @Test
    void toEntityMapsTheCreateRequestAndInitializesTheAuditFields() {
        CreateBranchRequest request = new CreateBranchRequest();
        request.setName("Downtown");
        request.setUbication("Main street 100");
        request.setPhoneNumber("555-0100");

        Branch branch = mapper.toEntity(request, "company-1", "user-1");

        assertEquals("Downtown", branch.getName());
        assertEquals("Main street 100", branch.getUbication());
        assertEquals("555-0100", branch.getPhoneNumber());
        assertEquals("company-1", branch.getCompanyOid());
        assertEquals("user-1", branch.getByUserOid());
        assertNotNull(branch.getCreatedDate());
        assertEquals(branch.getCreatedDate(), branch.getUpdatedDate());
        assertFalse(branch.getIsDelete());
        assertTrue(branch.getIsActive());
    }

    @Test
    void toResponseCopiesEveryField() {
        LocalDateTime createdDate = LocalDateTime.of(2024, 1, 1, 10, 0);
        Branch branch = Branch.builder()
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

        BranchResponse response = mapper.toResponse(branch);

        assertEquals("b-1", response.getId());
        assertEquals("Downtown", response.getName());
        assertEquals("Main street 100", response.getUbication());
        assertEquals("555-0100", response.getPhoneNumber());
        assertEquals("company-1", response.getCompanyOid());
        assertEquals(createdDate, response.getCreatedDate());
        assertEquals(createdDate, response.getUpdatedDate());
        assertEquals("user-1", response.getByUserOid());
        assertFalse(response.getIsDeleted());
        assertTrue(response.getIsActive());
    }

    @Test
    void applyUpdateOverridesTheEditableFieldsAndRefreshesTheUpdateDate() {
        LocalDateTime createdDate = LocalDateTime.of(2024, 1, 1, 10, 0);
        Branch existing = Branch.builder()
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
        UpdateBranchRequest request = new UpdateBranchRequest();
        request.setName("North");
        request.setUbication("Second street 200");
        request.setPhoneNumber("555-0200");
        request.setIsActive(false);

        Branch updated = mapper.applyUpdate(existing, request, "company-2");

        assertEquals("b-1", updated.getId());
        assertEquals("North", updated.getName());
        assertEquals("Second street 200", updated.getUbication());
        assertEquals("555-0200", updated.getPhoneNumber());
        assertEquals("company-2", updated.getCompanyOid());
        assertEquals(createdDate, updated.getCreatedDate());
        assertEquals("user-1", updated.getByUserOid());
        assertFalse(updated.getIsDelete());
        assertFalse(updated.getIsActive());
        assertTrue(updated.getUpdatedDate().isAfter(createdDate));
    }

    @Test
    void applyUpdateKeepsTheExistingValuesWhenTheRequestFieldIsNull() {
        LocalDateTime createdDate = LocalDateTime.of(2024, 1, 1, 10, 0);
        Branch existing = Branch.builder()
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

        Branch updated = mapper.applyUpdate(existing, new UpdateBranchRequest(), "company-1");

        assertEquals("Downtown", updated.getName());
        assertEquals("Main street 100", updated.getUbication());
        assertEquals("555-0100", updated.getPhoneNumber());
        assertEquals("company-1", updated.getCompanyOid());
        assertFalse(updated.getIsDelete());
        assertTrue(updated.getIsActive());
    }
}
