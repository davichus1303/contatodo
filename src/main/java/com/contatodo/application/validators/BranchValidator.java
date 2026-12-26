package com.contatodo.application.validators;

import com.contatodo.application.dto.request.CreateBranchRequest;
import com.contatodo.application.dto.request.UpdateBranchRequest;
import com.contatodo.domain.entities.Branch;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.repositories.BranchRepository;
import com.contatodo.shared.constants.BranchConstants;
import com.contatodo.shared.constants.ResponseConstants;
import com.contatodo.shared.exceptions.InvalidRequestException;
import com.contatodo.shared.validators.FieldValidator;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Validator for branch requests and identifiers.
 */
@Component
public class BranchValidator {

    private final BranchRepository branchRepository;
    private final FieldValidator fieldValidator;

    /**
     * Creates a branch validator.
     *
     * @param branchRepository Branch repository port.
     * @param fieldValidator Shared field validator.
     */
    public BranchValidator(BranchRepository branchRepository, FieldValidator fieldValidator) {
        this.branchRepository = branchRepository;
        this.fieldValidator = fieldValidator;
    }

    /**
     * Validates a create branch request.
     *
     * @param request Create branch request.
     * @throws InvalidRequestException when the request is missing or the name is blank.
     */
    public void validateCreateRequest(CreateBranchRequest request) {
        List<String> errors = fieldValidator.createErrorList();

        if (request == null) {
            errors.add(BranchConstants.BRANCH_REQUIRED);
            fieldValidator.throwIfHasErrors(errors);
            return;
        }

        fieldValidator.validateRequired(request.getName(), BranchConstants.NAME_REQUIRED, errors);
        fieldValidator.throwIfHasErrors(errors);
    }

    /**
     * Validates an update branch request.
     *
     * <p>Every field is optional; a provided name must not be blank.</p>
     *
     * @param request Update branch request.
     * @throws InvalidRequestException when the request is missing or a provided name is blank.
     */
    public void validateUpdateRequest(UpdateBranchRequest request) {
        List<String> errors = fieldValidator.createErrorList();

        if (request == null) {
            errors.add(BranchConstants.BRANCH_REQUIRED);
            fieldValidator.throwIfHasErrors(errors);
            return;
        }

        if (request.getName() != null) {
            fieldValidator.validateRequired(request.getName(), BranchConstants.NAME_REQUIRED, errors);
        }

        fieldValidator.throwIfHasErrors(errors);
    }

    /**
     * Resolves a non-deleted branch owned by the given company.
     *
     * @param companyOid Owning company.
     * @param branchOid Branch identifier.
     * @return Full persisted branch.
     * @throws InvalidRequestException when the branch does not exist or is deleted.
     */
    public Branch requireExisting(CompanyOid companyOid, String branchOid) {
        return branchRepository.findNotDeletedByCompanyAndOid(companyOid, branchOid)
                .orElseThrow(() -> new InvalidRequestException(
                        ResponseConstants.VALIDATION_ERROR_MESSAGE,
                        List.of(BranchConstants.NOT_FOUND_ERROR)
                ));
    }
}
