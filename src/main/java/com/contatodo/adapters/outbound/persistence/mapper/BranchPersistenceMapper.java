package com.contatodo.adapters.outbound.persistence.mapper;

import com.contatodo.adapters.outbound.persistence.document.BranchDocument;
import com.contatodo.domain.entities.Branch;
import org.springframework.stereotype.Component;

/**
 * Mapper between {@link Branch} domain entities and MongoDB branch documents.
 */
@Component
public class BranchPersistenceMapper implements PersistenceMapper<BranchDocument, Branch> {

    /**
     * Maps a branch entity to a document.
     *
     * @param branch Branch entity.
     * @return Branch document.
     */
    public BranchDocument toDocument(Branch branch) {
        BranchDocument document = new BranchDocument();
        document.setId(branch.getId());
        document.setName(branch.getName());
        document.setUbication(branch.getUbication());
        document.setPhoneNumber(branch.getPhoneNumber());
        document.setCompanyOid(branch.getCompanyOid());
        document.setCreatedDate(branch.getCreatedDate());
        document.setUpdatedDate(branch.getUpdatedDate());
        document.setByUserOid(branch.getByUserOid());
        document.setIsDelete(branch.getIsDelete());
        document.setIsActive(branch.getIsActive());
        return document;
    }

    /**
     * Maps a branch document to an entity.
     *
     * @param document Branch document.
     * @return Branch entity.
     */
    public Branch toEntity(BranchDocument document) {
        return Branch.builder()
                .id(document.getId())
                .name(document.getName())
                .ubication(document.getUbication())
                .phoneNumber(document.getPhoneNumber())
                .companyOid(document.getCompanyOid())
                .createdDate(document.getCreatedDate())
                .updatedDate(document.getUpdatedDate())
                .byUserOid(document.getByUserOid())
                .isDelete(document.getIsDelete())
                .isActive(document.getIsActive())
                .build();
    }
}
