package com.contatodo.application.mapper;

import com.contatodo.application.dto.request.CreateBranchRequest;
import com.contatodo.application.dto.request.UpdateBranchRequest;
import com.contatodo.application.dto.response.BranchResponse;
import com.contatodo.application.dto.response.BranchReferenceResponse;
import com.contatodo.domain.entities.Branch;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Mapper for branch entities and DTOs.
 */
@Component
public class BranchMapper implements ResponseMapper<Branch, BranchResponse> {

    /**
     * Maps a create request to a domain entity.
     *
     * @param request Create branch request.
     * @param companyOid Owning company identifier.
     * @param byUserOid Identifier of the user that creates it.
     * @return Branch entity.
     */
    public Branch toEntity(CreateBranchRequest request, String companyOid, String byUserOid) {
        LocalDateTime now = LocalDateTime.now();
        return Branch.builder()
                .name(request.getName())
                .ubication(request.getUbication())
                .phoneNumber(request.getPhoneNumber())
                .companyOid(companyOid)
                .createdDate(now)
                .updatedDate(now)
                .byUserOid(byUserOid)
                .isDelete(false)
                .isActive(true)
                .build();
    }

    /**
     * Maps a branch entity to a response DTO.
     *
     * @param branch Branch entity.
     * @return Branch response.
     */
    public BranchResponse toResponse(Branch branch) {
        BranchResponse response = new BranchResponse();
        response.setId(branch.getId());
        response.setName(branch.getName());
        response.setUbication(branch.getUbication());
        response.setPhoneNumber(branch.getPhoneNumber());
        response.setCompanyOid(branch.getCompanyOid());
        response.setCreatedDate(branch.getCreatedDate());
        response.setUpdatedDate(branch.getUpdatedDate());
        response.setByUserOid(branch.getByUserOid());
        response.setIsDeleted(branch.getIsDelete());
        response.setIsActive(branch.getIsActive());
        return response;
    }

    /**
     * Maps a branch entity to a lightweight reference response.
     *
     * @param branch Branch entity.
     * @return Branch reference with only the identifier and name.
     */
    public BranchReferenceResponse toReferenceResponse(Branch branch) {
        BranchReferenceResponse response = new BranchReferenceResponse();
        response.setOid(branch.getId());
        response.setName(branch.getName());
        return response;
    }

    /**
     * Produces an updated copy of an existing branch applying request changes.
     *
     * <p>Only the fields present in the request are applied; a null field keeps
     * the current value. The identifier, the logical delete flag, the creation
     * date and the creator are never changed. Every update refreshes the
     * update date.</p>
     *
     * @param existing Current persisted branch.
     * @param request Update branch request.
     * @param companyOid Owning company identifier to persist.
     * @return New immutable branch instance with the changes applied.
     */
    public Branch applyUpdate(Branch existing, UpdateBranchRequest request, String companyOid) {
        return Branch.builder()
                .id(existing.getId())
                .name(request.getName() != null ? request.getName() : existing.getName())
                .ubication(request.getUbication() != null ? request.getUbication() : existing.getUbication())
                .phoneNumber(request.getPhoneNumber() != null ? request.getPhoneNumber() : existing.getPhoneNumber())
                .companyOid(companyOid)
                .createdDate(existing.getCreatedDate())
                .updatedDate(LocalDateTime.now())
                .byUserOid(existing.getByUserOid())
                .isDelete(existing.getIsDelete())
                .isActive(request.getIsActive() != null ? request.getIsActive() : existing.getIsActive())
                .build();
    }
}
