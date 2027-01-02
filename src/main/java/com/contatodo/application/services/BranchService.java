package com.contatodo.application.services;

import com.contatodo.application.dto.request.CreateBranchRequest;
import com.contatodo.application.dto.request.UpdateBranchRequest;
import com.contatodo.application.dto.response.BranchResponse;
import com.contatodo.application.mapper.BranchMapper;
import com.contatodo.application.port.AuthenticatedUserProvider;
import com.contatodo.application.port.ModulePermissionChecker;
import com.contatodo.application.validators.BranchValidator;
import com.contatodo.domain.entities.Branch;
import com.contatodo.domain.entities.User;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.model.ModulePermissionAction;
import com.contatodo.domain.repositories.BranchRepository;
import com.contatodo.domain.repositories.ProductRepository;
import com.contatodo.domain.repositories.UserRepository;
import com.contatodo.shared.constants.BranchConstants;
import com.contatodo.shared.constants.ModuleConstants;
import com.contatodo.shared.constants.ResponseConstants;
import com.contatodo.shared.exceptions.InvalidRequestException;
import com.contatodo.shared.utils.PersistenceErrorTranslator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service containing branch business logic.
 */
@Service
public class BranchService {

    private final BranchRepository branchRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final BranchMapper branchMapper;
    private final BranchValidator branchValidator;
    private final CompanyService companyService;
    private final AuthenticatedUserProvider authenticatedUserProvider;
    private final ModulePermissionChecker modulePermissionChecker;
    private final ProductService productService;

    /**
     * Creates a branch service.
     *
     * @param branchRepository Branch repository port.
     * @param productRepository Product repository port.
     * @param userRepository User repository port.
     * @param branchMapper Branch mapper.
     * @param branchValidator Branch validator.
     * @param companyService Company service used to resolve the owning company.
     * @param authenticatedUserProvider Authenticated user provider.
     * @param modulePermissionChecker Module permission checker.
     * @param productService Product service used to transfer products to a new branch.
     */
    public BranchService(
            BranchRepository branchRepository,
            ProductRepository productRepository,
            UserRepository userRepository,
            BranchMapper branchMapper,
            BranchValidator branchValidator,
            CompanyService companyService,
            AuthenticatedUserProvider authenticatedUserProvider,
            ModulePermissionChecker modulePermissionChecker,
            ProductService productService
    ) {
        this.branchRepository = branchRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.branchMapper = branchMapper;
        this.branchValidator = branchValidator;
        this.companyService = companyService;
        this.authenticatedUserProvider = authenticatedUserProvider;
        this.modulePermissionChecker = modulePermissionChecker;
        this.productService = productService;
    }

    /**
     * Retrieves every non-deleted branch of the resolved company, regardless of
     * its active flag.
     *
     * @param requestedCompanyOid Company identifier supplied in the request.
     * @return List of branch responses.
     */
    public List<BranchResponse> getBranches(String requestedCompanyOid) {
        modulePermissionChecker.requirePermission(ModuleConstants.BRANCH_LINK, ModulePermissionAction.VIEW);
        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        List<Branch> branches = branchRepository.findAllNotDeletedByCompany(companyOid);
        return branchMapper.toResponseList(branches);
    }

    /**
     * Retrieves the active, non-deleted branches of the resolved company.
     *
     * <p>Selection forms must not filter branch state themselves: the read model
     * returned here is already restricted by the repository query. Available to
     * any authenticated session of the company without catalog permissions.</p>
     *
     * @param requestedCompanyOid Company identifier supplied in the request.
     * @return List of active branch responses.
     */
    public List<BranchResponse> getActiveBranches(String requestedCompanyOid) {
        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        List<Branch> branches = branchRepository.findActiveByCompany(companyOid);
        return branchMapper.toResponseList(branches);
    }

    /**
     * Creates a new branch for the resolved company.
     *
     * <p>A branch is unique by name inside its company. Deleted branches do not
     * reserve their name, so only non-deleted branches are checked. Persistence
     * failures are formatted and propagated to the global exception handler.
     * When requested, existing company products are transferred to the new
     * branch as part of the same transaction.</p>
     *
     * @param request Create branch request.
     * @return Created branch response.
     * @throws InvalidRequestException when the name already exists or the branch cannot be saved.
     */
    @Transactional
    public BranchResponse createBranch(CreateBranchRequest request) {
        modulePermissionChecker.requirePermission(ModuleConstants.BRANCH_LINK, ModulePermissionAction.CREATE);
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
        Branch savedBranch = PersistenceErrorTranslator.translate(
                () -> branchRepository.save(branch), BranchConstants.CREATE_ERROR);

        if (Boolean.TRUE.equals(request.getTransferProducts())) {
            productService.transferProductsToNewBranch(companyOid, savedBranch);
        }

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
        modulePermissionChecker.requirePermission(ModuleConstants.BRANCH_LINK, ModulePermissionAction.UPDATE);
        branchValidator.validateUpdateRequest(request);

        CompanyOid sourceCompanyOid = companyService.resolveRequiredCompanyOid(requestedCompanyOid);
        CompanyOid targetCompanyOid = companyService.resolveTargetCompanyOid(sourceCompanyOid, request.getCompanyOid());
        Branch existingBranch = branchValidator.requireExisting(sourceCompanyOid, branchOid);
        Branch updatedBranch = branchMapper.applyUpdate(existingBranch, request, targetCompanyOid.value());
        Branch savedBranch = PersistenceErrorTranslator.translate(
                () -> branchRepository.save(updatedBranch), BranchConstants.UPDATE_ERROR);
        return branchMapper.toResponse(savedBranch);
    }

    /**
     * Performs the logical deletion of a branch and deactivates its associated users.
     *
     * <p>The full persisted object is resolved and validated first. Deletion is
     * rejected when any product of the company still holds positive stock in
     * that branch. Once the branch is marked as deleted, every active user
     * linked to it is deactivated without flagging the user as deleted.
     * Persistence failures are formatted and propagated to the global exception
     * handler.</p>
     *
     * @param branchOid Branch identifier to delete.
     * @param requestedCompanyOid Company identifier supplied in the request.
     * @throws InvalidRequestException when the branch does not exist, still has stock,
     *                                  or cannot be saved.
     */
    public void deleteBranch(String branchOid, String requestedCompanyOid) {
        modulePermissionChecker.requirePermission(ModuleConstants.BRANCH_LINK, ModulePermissionAction.DELETE);
        CompanyOid companyOid = companyService.resolveRequiredCompanyOid(requestedCompanyOid);
        Branch existingBranch = branchValidator.requireExisting(companyOid, branchOid);

        if (productRepository.existsByCompanyAndBranchWithPositiveStock(companyOid, branchOid)) {
            throw new InvalidRequestException(
                    BranchConstants.BRANCH_WITH_STOCK_ERROR,
                    List.of(BranchConstants.BRANCH_WITH_STOCK_ERROR)
            );
        }

        PersistenceErrorTranslator.translate(() -> {
            branchRepository.save(existingBranch.markDeleted());
            List<User> branchUsers = userRepository.findActiveByCompanyAndBranchOid(companyOid, branchOid);
            for (User user : branchUsers) {
                userRepository.save(user.deactivate());
            }
            return null;
        }, BranchConstants.DELETE_ERROR);
    }
}
