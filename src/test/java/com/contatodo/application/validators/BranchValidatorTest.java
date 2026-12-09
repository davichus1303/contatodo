package com.contatodo.application.validators;

import com.contatodo.application.dto.request.CreateBranchRequest;
import com.contatodo.application.dto.request.UpdateBranchRequest;
import com.contatodo.domain.entities.Branch;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.repositories.BranchRepository;
import com.contatodo.shared.constants.BranchConstants;
import com.contatodo.shared.exceptions.InvalidRequestException;
import com.contatodo.shared.validators.FieldValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link BranchValidator}.
 */
@ExtendWith(MockitoExtension.class)
class BranchValidatorTest {

    @Mock
    private BranchRepository branchRepository;

    private BranchValidator branchValidator;

    @BeforeEach
    void setUp() {
        branchValidator = new BranchValidator(branchRepository, new FieldValidator());
    }

    @Test
    void validateCreateRequestRejectsAMissingRequest() {
        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> branchValidator.validateCreateRequest(null)
        );

        assertEquals(List.of(BranchConstants.BRANCH_REQUIRED), exception.getDetails());
    }

    @Test
    void validateCreateRequestRejectsABlankName() {
        CreateBranchRequest request = new CreateBranchRequest();
        request.setName(" ");

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> branchValidator.validateCreateRequest(request)
        );

        assertTrue(exception.getDetails().size() == 1);
    }

    @Test
    void validateCreateRequestAcceptsAValidName() {
        CreateBranchRequest request = new CreateBranchRequest();
        request.setName("Downtown");

        branchValidator.validateCreateRequest(request);
    }

    @Test
    void validateUpdateRequestRejectsAMissingRequest() {
        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> branchValidator.validateUpdateRequest(null)
        );

        assertEquals(List.of(BranchConstants.BRANCH_REQUIRED), exception.getDetails());
    }

    @Test
    void validateUpdateRequestRejectsABlankName() {
        UpdateBranchRequest request = new UpdateBranchRequest();
        request.setName("");

        assertThrows(InvalidRequestException.class, () -> branchValidator.validateUpdateRequest(request));
    }

    @Test
    void validateUpdateRequestAcceptsAnEmptyBody() {
        branchValidator.validateUpdateRequest(new UpdateBranchRequest());
    }

    @Test
    void requireExistingReturnsTheFullBranch() {
        Branch branch = Branch.builder()
                .id("b-1")
                .name("Downtown")
                .build();
        when(branchRepository.findNotDeletedByCompanyAndOid(CompanyOid.of("company-1"), "b-1"))
                .thenReturn(Optional.of(branch));

        Branch result = branchValidator.requireExisting(CompanyOid.of("company-1"), "b-1");

        assertEquals(branch, result);
    }

    @Test
    void requireExistingRejectsAMissingBranch() {
        when(branchRepository.findNotDeletedByCompanyAndOid(CompanyOid.of("company-1"), "b-9"))
                .thenReturn(Optional.empty());

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> branchValidator.requireExisting(CompanyOid.of("company-1"), "b-9")
        );

        assertEquals(List.of(BranchConstants.NOT_FOUND_ERROR), exception.getDetails());
    }
}
