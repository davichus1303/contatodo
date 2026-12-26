package com.contatodo.application.mapper;

import com.contatodo.application.dto.request.CreateAcquisitionTypeRequest;
import com.contatodo.application.dto.request.UpdateAcquisitionTypeRequest;
import com.contatodo.application.dto.response.AcquisitionTypeResponse;
import com.contatodo.domain.entities.AcquisitionType;
import com.contatodo.domain.model.CompanyOid;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Mapper for acquisition type entities and DTOs.
 */
@Component
public class AcquisitionTypeMapper implements ResponseMapper<AcquisitionType, AcquisitionTypeResponse> {

    /**
     * Maps a create request to a domain entity.
     *
     * @param request Create acquisition type request.
     * @param byUserOid Authenticated owner identifier.
     * @param companyOid Owning company identifier.
     * @return Acquisition type entity.
     */
    public AcquisitionType toEntity(CreateAcquisitionTypeRequest request, String byUserOid, CompanyOid companyOid) {
        LocalDateTime now = LocalDateTime.now();
        return AcquisitionType.builder()
                .name(request.getName())
                .description(request.getDescription())
                .byUserOid(byUserOid)
                .affectsInventory(request.getAffectsInventory() != null ? request.getAffectsInventory() : false)
                .companyOid(companyOid)
                .isActive(true)
                .isDeleted(false)
                .createdDate(now)
                .updatedDate(now)
                .build();
    }

    /**
     * Maps an acquisition type entity to a response DTO.
     *
     * @param acquisitionType Acquisition type entity.
     * @return Acquisition type response.
     */
    public AcquisitionTypeResponse toResponse(AcquisitionType acquisitionType) {
        AcquisitionTypeResponse response = new AcquisitionTypeResponse();
        response.setId(acquisitionType.getId());
        response.setName(acquisitionType.getName());
        response.setDescription(acquisitionType.getDescription());
        response.setByUserOid(acquisitionType.getByUserOid());
        response.setUpdatedByUserOid(acquisitionType.getUpdatedByUserOid());
        response.setIsActive(acquisitionType.getIsActive());
        response.setIsDeleted(acquisitionType.getIsDeleted());
        response.setAffectsInventory(acquisitionType.getAffectsInventory());
        response.setCompanyOid(acquisitionType.getCompanyOid() != null
                ? acquisitionType.getCompanyOid().value() : null);
        response.setCreatedDate(acquisitionType.getCreatedDate());
        response.setUpdatedDate(acquisitionType.getUpdatedDate());
        return response;
    }

    /**
     * Updates an existing acquisition type entity from an update request.
     * Only updates editable fields (name, description, isActive, and affectsInventory).
     *
     * @param acquisitionType Existing acquisition type entity.
     * @param request Update acquisition type request.
     * @param updatedByUserOid Identifier of the user that last updated it.
     * @param companyOid Owning company the type is claimed by; also claims shared legacy types.
     */
    public AcquisitionType updateEntityFromRequest(AcquisitionType existing, UpdateAcquisitionTypeRequest request, String updatedByUserOid, CompanyOid companyOid) {
        LocalDateTime now = LocalDateTime.now();
        return AcquisitionType.builder()
                .id(existing.getId())
                .name(request.getName() != null ? request.getName() : existing.getName())
                .description(request.getDescription() != null ? request.getDescription() : existing.getDescription())
                .byUserOid(existing.getByUserOid())
                .updatedByUserOid(updatedByUserOid)
                .isActive(request.getIsActive() != null ? request.getIsActive() : existing.getIsActive())
                .isDeleted(existing.getIsDeleted())
                .affectsInventory(request.getAffectsInventory() != null ? request.getAffectsInventory() : existing.getAffectsInventory())
                .companyOid(companyOid)
                .createdDate(existing.getCreatedDate())
                .updatedDate(now)
                .build();
    }
}
