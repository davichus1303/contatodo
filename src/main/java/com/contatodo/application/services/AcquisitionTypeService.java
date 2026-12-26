package com.contatodo.application.services;

import com.contatodo.application.dto.request.CreateAcquisitionTypeRequest;
import com.contatodo.application.dto.request.UpdateAcquisitionTypeRequest;
import com.contatodo.application.dto.response.AcquisitionTypeResponse;
import com.contatodo.application.mapper.AcquisitionTypeMapper;
import com.contatodo.application.port.AuthenticatedUserProvider;
import com.contatodo.application.port.CompanyContextProvider;
import com.contatodo.application.port.ModulePermissionChecker;
import com.contatodo.application.validators.AcquisitionTypeValidator;
import com.contatodo.domain.entities.AcquisitionType;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.model.ModulePermissionAction;
import com.contatodo.domain.repositories.AcquisitionTypeRepository;
import org.springframework.stereotype.Service;
import com.contatodo.shared.constants.AcquisitionTypeConstants;
import com.contatodo.shared.constants.ModuleConstants;
import com.contatodo.shared.exceptions.ResourceNotFoundException;

import java.util.List;

/**
 * Service containing acquisition type business logic.
 */
@Service
public class AcquisitionTypeService {

    private final AcquisitionTypeRepository acquisitionTypeRepository;
    private final AcquisitionTypeValidator acquisitionTypeValidator;
    private final AcquisitionTypeMapper acquisitionTypeMapper;
    private final AuthenticatedUserProvider authenticatedUserProvider;
    private final CompanyService companyService;
    private final CompanyContextProvider companyContextProvider;
    private final ModulePermissionChecker modulePermissionChecker;

    /**
     * Creates an acquisition type service.
     *
     * @param acquisitionTypeRepository Acquisition type repository port.
     * @param acquisitionTypeValidator Acquisition type validator.
     * @param acquisitionTypeMapper Acquisition type mapper.
     * @param authenticatedUserProvider Authenticated user provider.
     * @param companyService Company service used to resolve the owning company.
     * @param companyContextProvider Company context provider.
     * @param modulePermissionChecker Module permission checker.
     */
    public AcquisitionTypeService(
            AcquisitionTypeRepository acquisitionTypeRepository,
            AcquisitionTypeValidator acquisitionTypeValidator,
            AcquisitionTypeMapper acquisitionTypeMapper,
            AuthenticatedUserProvider authenticatedUserProvider,
            CompanyService companyService,
            CompanyContextProvider companyContextProvider,
            ModulePermissionChecker modulePermissionChecker
    ) {
        this.acquisitionTypeRepository = acquisitionTypeRepository;
        this.acquisitionTypeValidator = acquisitionTypeValidator;
        this.acquisitionTypeMapper = acquisitionTypeMapper;
        this.authenticatedUserProvider = authenticatedUserProvider;
        this.companyService = companyService;
        this.companyContextProvider = companyContextProvider;
        this.modulePermissionChecker = modulePermissionChecker;
    }

    /**
     * Creates a new acquisition type owned by the resolved company.
     *
     * @param request Create acquisition type request.
     * @return Created acquisition type response.
     */
    public AcquisitionTypeResponse createAcquisitionType(CreateAcquisitionTypeRequest request) {
        modulePermissionChecker.requirePermission(ModuleConstants.ACQUISITION_TYPES_LINK, ModulePermissionAction.CREATE);
        CompanyOid companyOid = companyService.resolveRequiredCompanyOid(request.getCompanyOid());
        acquisitionTypeValidator.validateCreateRequest(request, companyOid);

        String userOid = authenticatedUserProvider.getCurrentUserOid();
        AcquisitionType acquisitionType = acquisitionTypeMapper.toEntity(request, userOid, companyOid);
        AcquisitionType savedAcquisitionType = acquisitionTypeRepository.save(acquisitionType);
        return acquisitionTypeMapper.toResponse(savedAcquisitionType);
    }

    /**
     * Retrieves all active and non-deleted acquisition types visible to the
     * resolved company, including shared legacy types.
     *
     * @param requestedCompanyOid Company identifier supplied in the request.
     * @return List of acquisition type responses.
     */
    public List<AcquisitionTypeResponse> getActiveAcquisitionTypes(String requestedCompanyOid) {
        modulePermissionChecker.requirePermission(ModuleConstants.ACQUISITION_TYPES_LINK, ModulePermissionAction.VIEW);
        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        List<AcquisitionType> acquisitionTypes =
                acquisitionTypeRepository.findActiveAndNotDeletedByCompany(companyOid);
        return acquisitionTypeMapper.toResponseList(acquisitionTypes);
    }

    /**
     * Updates an existing acquisition type. The resolved company must own the
     * type or the type must be a shared legacy one, which the update claims
     * for that company.
     *
     * @param id Acquisition type ID.
     * @param request Update acquisition type request.
     * @return Updated acquisition type response.
     */
    public AcquisitionTypeResponse updateAcquisitionType(String id, UpdateAcquisitionTypeRequest request) {
        modulePermissionChecker.requirePermission(ModuleConstants.ACQUISITION_TYPES_LINK, ModulePermissionAction.UPDATE);
        CompanyOid companyOid = companyService.resolveRequiredCompanyOid(request.getCompanyOid());
        AcquisitionType existingAcquisitionType = acquisitionTypeRepository
                .findByIdAndCompanyOrGlobal(id, companyOid)
                .orElse(null);

        acquisitionTypeValidator.validateUpdateRequest(request, existingAcquisitionType, companyOid);

        AcquisitionType updatedAcquisitionType = acquisitionTypeRepository.save(
                acquisitionTypeMapper.updateEntityFromRequest(
                        existingAcquisitionType,
                        request,
                        authenticatedUserProvider.getCurrentUserOid(),
                        companyOid
                )
        );
        return acquisitionTypeMapper.toResponse(updatedAcquisitionType);
    }

    /**
     * Logically deletes an acquisition type. Company users can only delete
     * types owned by their company; shared legacy types require root.
     *
     * @param id Acquisition type ID.
     * @param requestedCompanyOid Company identifier supplied in the request.
     * @return Deleted acquisition type response.
     */
    public AcquisitionTypeResponse deleteAcquisitionType(String id, String requestedCompanyOid) {
        modulePermissionChecker.requirePermission(ModuleConstants.ACQUISITION_TYPES_LINK, ModulePermissionAction.DELETE);
        AcquisitionType existingAcquisitionType = findDeletableAcquisitionType(id, requestedCompanyOid);

        if (Boolean.TRUE.equals(existingAcquisitionType.getIsDeleted())) {
            throw new ResourceNotFoundException(AcquisitionTypeConstants.ALREADY_DELETED_ERROR);
        }

        AcquisitionType deletedAcquisitionType = acquisitionTypeRepository.save(existingAcquisitionType.markDeleted());
        return acquisitionTypeMapper.toResponse(deletedAcquisitionType);
    }

    /**
     * Retrieves all non-deleted acquisition types (both active and inactive)
     * visible to the resolved company, for administration.
     *
     * @param requestedCompanyOid Company identifier supplied in the request.
     * @return List of acquisition type responses ordered by name.
     */
    public List<AcquisitionTypeResponse> getAllNotDeletedAcquisitionTypes(String requestedCompanyOid) {
        modulePermissionChecker.requirePermission(ModuleConstants.ACQUISITION_TYPES_LINK, ModulePermissionAction.VIEW);
        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        List<AcquisitionType> acquisitionTypes =
                acquisitionTypeRepository.findAllNotDeletedByCompany(companyOid);
        return acquisitionTypeMapper.toResponseList(acquisitionTypes);
    }

    /**
     * Resolves the acquisition type the current actor is allowed to delete.
     *
     * @param id Acquisition type ID.
     * @param requestedCompanyOid Company identifier supplied in the request.
     * @return Deletable acquisition type entity.
     */
    private AcquisitionType findDeletableAcquisitionType(String id, String requestedCompanyOid) {
        if (companyContextProvider.isRoot()) {
            return acquisitionTypeRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException(AcquisitionTypeConstants.NOT_FOUND_ERROR));
        }
        CompanyOid companyOid = companyService.resolveRequiredCompanyOid(requestedCompanyOid);
        return acquisitionTypeRepository.findByIdAndCompanyOrGlobal(id, companyOid)
                .filter(type -> type.getCompanyOid() != null && type.getCompanyOid().equals(companyOid))
                .orElseThrow(() -> new ResourceNotFoundException(AcquisitionTypeConstants.NOT_FOUND_ERROR));
    }
}
