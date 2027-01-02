package com.contatodo.application.mapper;

import com.contatodo.application.dto.request.CreateUnitOfMeasureRequest;
import com.contatodo.application.dto.request.UpdateUnitOfMeasureRequest;
import com.contatodo.application.dto.response.UnitOfMeasureResponse;
import com.contatodo.domain.entities.UnitOfMeasure;
import org.springframework.stereotype.Component;

/**
 * Mapper for unit of measure entities and DTOs.
 */
@Component
public class UnitOfMeasureMapper implements ResponseMapper<UnitOfMeasure, UnitOfMeasureResponse> {

    /**
     * Maps a create request to a domain entity.
     *
     * @param request Create unit of measure request.
     * @param companyOid Owning company identifier.
     * @return Unit of measure entity.
     */
    public UnitOfMeasure toEntity(CreateUnitOfMeasureRequest request, String companyOid) {
        return UnitOfMeasure.builder()
                .name(request.getName())
                .abrev(request.getAbrev())
                .companyOid(companyOid)
                .isActive(true)
                .isDeleted(false)
                .isDivisible(request.getIsDivisible() != null ? request.getIsDivisible() : false)
                .isPack(request.getIsPack() != null ? request.getIsPack() : false)
                .isDefault(request.getIsDefault() != null ? request.getIsDefault() : false)
                .build();
    }

    /**
     * Maps a unit of measure entity to a response DTO.
     *
     * @param unitOfMeasure Unit of measure entity.
     * @return Unit of measure response.
     */
    public UnitOfMeasureResponse toResponse(UnitOfMeasure unitOfMeasure) {
        UnitOfMeasureResponse response = new UnitOfMeasureResponse();
        response.setId(unitOfMeasure.getId());
        response.setName(unitOfMeasure.getName());
        response.setAbrev(unitOfMeasure.getAbrev());
        response.setCompanyOid(unitOfMeasure.getCompanyOid());
        response.setIsActive(unitOfMeasure.getIsActive());
        response.setIsDeleted(unitOfMeasure.getIsDeleted());
        response.setIsDivisible(unitOfMeasure.getIsDivisible());
        response.setIsPack(unitOfMeasure.getIsPack());
        response.setIsDefault(unitOfMeasure.getIsDefault());
        return response;
    }

    /**
     * Updates an existing unit of measure entity from an update request.
     * Only updates editable fields (name, abbreviation, active flag, logical
     * delete flag and divisible flag).
     *
     * @param existing Existing unit of measure entity.
     * @param request Update unit of measure request.
     * @return Updated unit of measure entity.
     */
    public UnitOfMeasure updateEntityFromRequest(UnitOfMeasure existing, UpdateUnitOfMeasureRequest request) {
        boolean isDeleted = Boolean.TRUE.equals(request.getIsDeleted());
        return UnitOfMeasure.builder()
                .id(existing.getId())
                .name(request.getName() != null ? request.getName() : existing.getName())
                .abrev(request.getAbrev() != null ? request.getAbrev() : existing.getAbrev())
                .companyOid(existing.getCompanyOid())
                .isActive(request.getIsActive() != null ? request.getIsActive() : existing.getIsActive())
                .isDeleted(request.getIsDeleted() != null ? request.getIsDeleted() : existing.getIsDeleted())
                .isDivisible(request.getIsDivisible() != null ? request.getIsDivisible() : existing.getIsDivisible())
                .isPack(request.getIsPack() != null ? request.getIsPack() : existing.getIsPack())
                .isDefault(isDeleted ? false
                        : request.getIsDefault() != null ? request.getIsDefault() : existing.getIsDefault())
                .build();
    }
}
