package com.contatodo.application.services;

import com.contatodo.application.dto.request.CreateUnitOfMeasureRequest;
import com.contatodo.application.dto.request.UpdateUnitOfMeasureRequest;
import com.contatodo.application.dto.response.UnitOfMeasureResponse;
import com.contatodo.application.mapper.UnitOfMeasureMapper;
import com.contatodo.domain.entities.UnitOfMeasure;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.repositories.UnitOfMeasureRepository;
import com.contatodo.shared.constants.ResponseConstants;
import com.contatodo.shared.constants.UnitOfMeasureConstants;
import com.contatodo.shared.exceptions.InvalidRequestException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Service containing unit of measure business logic.
 */
@Service
public class UnitOfMeasureService {

    private final UnitOfMeasureRepository unitOfMeasureRepository;
    private final UnitOfMeasureMapper unitOfMeasureMapper;
    private final CompanyService companyService;

    /**
     * Creates a unit of measure service.
     *
     * @param unitOfMeasureRepository Unit of measure repository port.
     * @param unitOfMeasureMapper Unit of measure mapper.
     * @param companyService Company service used to resolve the owning company.
     */
    public UnitOfMeasureService(
            UnitOfMeasureRepository unitOfMeasureRepository,
            UnitOfMeasureMapper unitOfMeasureMapper,
            CompanyService companyService
    ) {
        this.unitOfMeasureRepository = unitOfMeasureRepository;
        this.unitOfMeasureMapper = unitOfMeasureMapper;
        this.companyService = companyService;
    }

    /**
     * Retrieves the active, non-deleted units of measure of the resolved company.
     *
     * @param requestedCompanyOid Company identifier supplied in the request.
     * @return List of unit of measure responses.
     */
    public List<UnitOfMeasureResponse> getActiveUnitsOfMeasure(String requestedCompanyOid) {
        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        List<UnitOfMeasure> unitsOfMeasure = unitOfMeasureRepository.findActiveByCompany(companyOid);
        return unitOfMeasureMapper.toResponseList(unitsOfMeasure);
    }

    /**
     * Creates a new unit of measure for the resolved company.
     *
     * <p>The owning company is resolved from the session claim, falling back to
     * the requested company. When a non-deleted unit with the same name
     * already exists in that company nothing is written and a formatted
     * validation error is returned. Deactivated units still reserve their
     * name, so only deleted units free it.</p>
     *
     * @param request Create unit of measure request.
     * @return Created unit of measure response.
     * @throws com.contatodo.shared.exceptions.InvalidRequestException when the name already exists.
     */
    public UnitOfMeasureResponse createUnitOfMeasure(CreateUnitOfMeasureRequest request) {
        CompanyOid companyOid = companyService.resolveRequiredCompanyOid(request.getCompanyOid());

        if (findExistingUnitOfMeasure(companyOid, request.getName()).isPresent()) {
            throw new InvalidRequestException(
                    ResponseConstants.VALIDATION_ERROR_MESSAGE,
                    List.of(UnitOfMeasureConstants.NAME_ALREADY_EXISTS_ERROR)
            );
        }

        UnitOfMeasure unitOfMeasure = unitOfMeasureMapper.toEntity(request, companyOid.value());
        UnitOfMeasure savedUnitOfMeasure = unitOfMeasureRepository.save(unitOfMeasure);
        enforceSingleDefault(companyOid, savedUnitOfMeasure, UnitOfMeasureConstants.CREATE_ERROR);
        return unitOfMeasureMapper.toResponse(savedUnitOfMeasure);
    }

    /**
     * Ensures the given unit is the only default unit of its company.
     *
     * <p>When the target unit is flagged as default, every other non-deleted
     * unit of the same company that still carries the default flag is
     * persisted with the flag cleared. Non-default targets leave the company
     * untouched.</p>
     *
     * @param companyOid Owning company.
     * @param target Saved unit of measure being created or updated.
     * @param errorMessage Detail message used when clearing another default fails.
     */
    private void enforceSingleDefault(CompanyOid companyOid, UnitOfMeasure target, String errorMessage) {
        if (!Boolean.TRUE.equals(target.getIsDefault())) {
            return;
        }
        List<UnitOfMeasure> unitsOfMeasure = unitOfMeasureRepository.findAllNotDeletedByCompany(companyOid);
        for (UnitOfMeasure unitOfMeasure : unitsOfMeasure) {
            if (unitOfMeasure.getId() != null && unitOfMeasure.getId().equals(target.getId())) {
                continue;
            }
            if (Boolean.TRUE.equals(unitOfMeasure.getIsDefault())) {
                try {
                    unitOfMeasureRepository.save(unitOfMeasure.clearDefault());
                } catch (Exception e) {
                    throw new InvalidRequestException(
                            ResponseConstants.VALIDATION_ERROR_MESSAGE,
                            List.of(errorMessage)
                    );
                }
            }
        }
    }

    /**
     * Finds the existing unit of measure with the given name inside the company.
     *
     * <p>Used by the create flow to enforce name uniqueness. A unit is
     * considered to exist when it is not deleted and belongs to the company,
     * regardless of its active flag: deactivated units still reserve the
     * name.</p>
     *
     * @param companyOid Owning company.
     * @param name Unit of measure name.
     * @return Optional matching unit of measure, empty when it does not exist.
     */
    public Optional<UnitOfMeasure> findExistingUnitOfMeasure(CompanyOid companyOid, String name) {
        return unitOfMeasureRepository.findNotDeletedByCompanyAndName(companyOid, name);
    }

    /**
     * Finds the active, non-deleted unit of measure with the given identifier
     * inside the given company.
     *
     * <p>Reusable by the update, delete and read flows. A unit is only returned
     * when it is active, not deleted and belongs to the company.</p>
     *
     * @param companyOid Owning company.
     * @param unitOfMeasuresOid Unit of measure identifier.
     * @return Optional matching unit of measure, empty when it does not exist.
     */
    public Optional<UnitOfMeasure> getUnitOfMeasuresByOid(CompanyOid companyOid, String unitOfMeasuresOid) {
        return unitOfMeasureRepository.findActiveByCompanyAndOid(companyOid, unitOfMeasuresOid);
    }

    /**
     * Updates the given unit of measure.
     *
     * <p>Returns {@code true} when the unit was saved without error. Persistence
     * failures propagate to the exception handler so the caller receives a
     * formatted error.</p>
     *
     * @param unitOfMeasure Unit of measure to update.
     * @return {@code true} when the save succeeded.
     */
    public boolean updateUnitOfMeasure(UnitOfMeasure unitOfMeasure) {
        unitOfMeasureRepository.save(unitOfMeasure);
        return true;
    }

    /**
     * Controls an update, merging the requested fields over the existing unit.
     *
     * <p>The owning company is resolved from the session claim, falling back to
     * the requested company. When no non-deleted unit of that company
     * matches the given identifier a formatted validation error is returned.
     * Otherwise the updated unit is saved and returned.</p>
     *
     * @param requestedCompanyOid Optional company identifier supplied in the request.
     * @param request Update unit of measure request.
     * @param unitOfMeasuresOid Unit of measure identifier to update.
     * @return Updated unit of measure response.
     * @throws com.contatodo.shared.exceptions.InvalidRequestException when the unit is missing or the update fails.
     */
    public UnitOfMeasureResponse updateUnitOfMeasureControl(
            String requestedCompanyOid, UpdateUnitOfMeasureRequest request, String unitOfMeasuresOid
    ) {
        CompanyOid companyOid = companyService.resolveRequiredCompanyOid(requestedCompanyOid);
        UnitOfMeasure unitOfMeasure = unitOfMeasureRepository.findNotDeletedByCompanyAndOid(companyOid, unitOfMeasuresOid)
                .orElseThrow(() -> new InvalidRequestException(
                        ResponseConstants.VALIDATION_ERROR_MESSAGE,
                        List.of(UnitOfMeasureConstants.NOT_FOUND_ERROR)
                ));

        UnitOfMeasure updatedUnitOfMeasure = unitOfMeasureMapper.updateEntityFromRequest(unitOfMeasure, request);
        if (updateUnitOfMeasure(updatedUnitOfMeasure)) {
            enforceSingleDefault(companyOid, updatedUnitOfMeasure, UnitOfMeasureConstants.UPDATE_ERROR);
            return unitOfMeasureMapper.toResponse(updatedUnitOfMeasure);
        }
        throw new InvalidRequestException(
                ResponseConstants.VALIDATION_ERROR_MESSAGE,
                List.of(UnitOfMeasureConstants.UPDATE_ERROR)
        );
    }

    /**
     * Performs the logical deletion of a unit of measure.
     *
     * <p>The owning company is resolved from the session claim, falling back to
     * the requested company. The existing unit is fetched regardless of its
     * active flag (inactive units can also be deleted) as long as it is not
     * already deleted and, when present, the deletion is delegated to
     * {@link #updateUnitOfMeasureControl(String, UpdateUnitOfMeasureRequest, String)}
     * with the active flag set to {@code false} and the logical delete flag set
     * to {@code true}.</p>
     *
     * @param unitOfMeasuresOid Unit of measure identifier to delete.
     * @param requestedCompanyOid Optional company identifier supplied in the request.
     * @throws com.contatodo.shared.exceptions.InvalidRequestException when the unit is missing.
     */
    public void deleteUnitOfMeasureControl(String unitOfMeasuresOid, String requestedCompanyOid) {
        CompanyOid companyOid = companyService.resolveRequiredCompanyOid(requestedCompanyOid);
        unitOfMeasureRepository.findNotDeletedByCompanyAndOid(companyOid, unitOfMeasuresOid)
                .orElseThrow(() -> new InvalidRequestException(
                        ResponseConstants.VALIDATION_ERROR_MESSAGE,
                        List.of(UnitOfMeasureConstants.NOT_FOUND_ERROR)
                ));

        UpdateUnitOfMeasureRequest request = new UpdateUnitOfMeasureRequest();
        request.setIsActive(false);
        request.setIsDeleted(true);
        updateUnitOfMeasureControl(requestedCompanyOid, request, unitOfMeasuresOid);
    }

    /**
     * Retrieves all non-deleted units of measure for administration (both active and inactive).
     *
     * @param companyOid Optional company identifier supplied in the request.
     * @return List of units of measure.
     */
    public List<UnitOfMeasureResponse> getAllNotDeletedUnitOfMeasures(String companyOid) {
        CompanyOid resolvedCompanyOid = companyService.resolveReadCompanyOid(companyOid);
        List<UnitOfMeasure> unitsOfMeasure = unitOfMeasureRepository.findAllNotDeletedByCompany(resolvedCompanyOid);
        return unitOfMeasureMapper.toResponseList(unitsOfMeasure);
    }

}
