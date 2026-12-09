package com.contatodo.application.services;

import com.contatodo.application.dto.request.CreateBranchRequest;
import com.contatodo.application.dto.request.UpdateBranchRequest;
import com.contatodo.application.dto.response.BranchResponse;
import com.contatodo.application.mapper.BranchMapper;
import com.contatodo.application.port.AuthenticatedUserProvider;
import com.contatodo.application.validators.BranchValidator;
import com.contatodo.domain.entities.Branch;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.repositories.BranchRepository;
import com.contatodo.shared.constants.BranchConstants;
import com.contatodo.shared.constants.ResponseConstants;
import com.contatodo.shared.exceptions.InvalidRequestException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Service containing branch business logic.
 */
@Service
public class BranchService {

    private final BranchRepository branchRepository;
    private final BranchMapper branchMapper;
    private final BranchValidator branchValidator;
    private final CompanyService companyService;
    private final AuthenticatedUserProvider authenticatedUserProvider;

    /**
     * Creates a branch service.
     *
     * @param branchRepository Branch repository port.
     * @param branchMapper Branch mapper.
     * @param branchValidator Branch validator.
     * @param companyService Company service used to resolve the owning company.
     * @param authenticatedUserProvider Authenticated user provider.
     */
    public BranchService(
            BranchRepository branchRepository,
            BranchMapper branchMapper,
            BranchValidator branchValidator,
            CompanyService companyService,
            AuthenticatedUserProvider authenticatedUserProvider
    ) {
        this.branchRepository = branchRepository;
        this.branchMapper = branchMapper;
        this.branchValidator = branchValidator;
        this.companyService = companyService;
        this.authenticatedUserProvider = authenticatedUserProvider;
    }

    /**
     * Retrieves every non-deleted branch of the resolved company, regardless of
     * its active flag.
     *
     * @param requestedCompanyOid Company identifier supplied in the request.
     * @return List of branch responses.
     */
    public List<BranchResponse> getBranches(String requestedCompanyOid) {
        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        List<Branch> branches = branchRepository.findAllNotDeletedByCompany(companyOid);
        return branchMapper.toResponseList(branches);
    }

    /**
     * Creates a new branch for the resolved company.
     *
     * <p>A branch is unique by name inside its company. Deleted branches do not
     * reserve their name, so only non-deleted branches are checked. Persistence
     * failures are formatted and propagated to the global exception handler.</p>
     *
     * @param request Create branch request.
     * @return Created branch response.
     * @throws InvalidRequestException when the name already exists or the branch cannot be saved.
     */
    public BranchResponse createBranch(CreateBranchRequest request) {
        branchValidator.validateCreateRequest(request);
        CompanyOid companyOid = companyService.resolveRequiredCompanyOid(request.getCompanyOid());

        if (branchRepository.findNotDeletedByCompanyAndName(companyOid, request.getName()).isPresent()) {
            throw new InvalidRequestException(
                    ResponseConstants.VALIDATION_ERROR_MESSAGE,
                    List.of(BranchConstants.NAME_ALREADY_EXISTS_ERROR)
            );
        }

        Branch branch = branchMapper.toEntity(
                request,
                companyOid.value(),
                authenticatedUserProvider.getCurrentUserOid()
        );
        Branch savedBranch = saveBranch(branch, BranchConstants.CREATE_ERROR);
        return branchMapper.toResponse(savedBranch);
    }

    /**
     * Updates an existing branch.
     *
     * <p>The branch is resolved and validated before anything is written. The
     * full persisted object returned by the validator is used to apply the
     * requested changes, and the update date is refreshed. Persistence failures
     * are formatted and propagated to the global exception handler.</p>
     *
     * @param branchOid Branch identifier to update.
     * @param requestedCompanyOid Company identifier supplied in the request.
     * @param request Update branch request.
     * @return Updated branch response.
     * @throws InvalidRequestException when the branch does not exist or cannot be saved.
     */
    public BranchResponse updateBranch(String branchOid, String requestedCompanyOid, UpdateBranchRequest request) {
        branchValidator.validateUpdateRequest(request);

        CompanyOid sourceCompanyOid = companyService.resolveRequiredCompanyOid(requestedCompanyOid);
        CompanyOid targetCompanyOid = resolveTargetCompanyOid(sourceCompanyOid, request.getCompanyOid());
        Branch existingBranch = branchValidator.requireExisting(sourceCompanyOid, branchOid);
        Branch updatedBranch = branchMapper.applyUpdate(existingBranch, request, targetCompanyOid.value());
        Branch savedBranch = saveBranch(updatedBranch, BranchConstants.UPDATE_ERROR);
        return branchMapper.toResponse(savedBranch);
    }

    /**
     * Performs the logical deletion of a branch.
     *
     * <p>The full persisted object is resolved and validated first; its delete
     * flag is then set and the update date refreshed. Persistence failures are
     * formatted and propagated to the global exception handler.</p>
     *
     * @param branchOid Branch identifier to delete.
     * @param requestedCompanyOid Company identifier supplied in the request.
     * @throws InvalidRequestException when the branch does not exist or cannot be saved.
     */
    public void deleteBranch(String branchOid, String requestedCompanyOid) {
        CompanyOid companyOid = companyService.resolveRequiredCompanyOid(requestedCompanyOid);
        Branch existingBranch = branchValidator.requireExisting(companyOid, branchOid);
        saveBranch(existingBranch.markDeleted(), BranchConstants.DELETE_ERROR);
    }

    /**
     * Resolves the company to persist on an update.
     *
     * <p>The session company always wins. Only a session without a company can
     * target the company supplied in the request body, falling back to the
     * source company resolved from the request parameter.</p>
     *
     * @param sourceCompanyOid Company resolved from the request parameter.
     * @param bodyCompanyOid Optional company identifier supplied in the body.
     * @return Company to persist.
     */
    private CompanyOid resolveTargetCompanyOid(CompanyOid sourceCompanyOid, String bodyCompanyOid) {
        if (bodyCompanyOid == null || bodyCompanyOid.isBlank()) {
            return sourceCompanyOid;
        }
        return companyService.resolveRequiredCompanyOid(bodyCompanyOid);
    }

    /**
     * Saves a branch translating persistence failures into a formatted request
     * error handled by the global exception handler.
     *
     * @param branch Branch to save.
     * @param errorMessage Message used when the save fails.
     * @return Saved branch.
     * @throws InvalidRequestException when the save fails.
     */
    private Branch saveBranch(Branch branch, String errorMessage) {
        try {
            return branchRepository.save(branch);
        } catch (RuntimeException exception) {
            throw new InvalidRequestException(
                    ResponseConstants.VALIDATION_ERROR_MESSAGE,
                    List.of(errorMessage)
            );
        }
    }
}
