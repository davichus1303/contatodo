package com.contatodo.adapters.outbound.persistence.mapper;

import com.contatodo.adapters.outbound.persistence.document.AcquisitionTypeDocument;
import com.contatodo.domain.entities.AcquisitionType;
import com.contatodo.domain.model.CompanyOid;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Mapper between {@link AcquisitionType} domain entities and MongoDB
 * acquisition type documents.
 */
@Component
public class AcquisitionTypePersistenceMapper implements PersistenceMapper<AcquisitionTypeDocument, AcquisitionType> {

    /**
     * Maps an acquisition type entity to a document.
     *
     * @param acquisitionType Acquisition type entity.
     * @return Acquisition type document.
     */
    public AcquisitionTypeDocument toDocument(AcquisitionType acquisitionType) {
        AcquisitionTypeDocument document = new AcquisitionTypeDocument();
        document.setId(acquisitionType.getId());
        document.setName(acquisitionType.getName());
        document.setDescription(acquisitionType.getDescription());
        document.setByUserOid(acquisitionType.getByUserOid());
        document.setUpdatedByUserOid(acquisitionType.getUpdatedByUserOid());
        document.setIsActive(acquisitionType.getIsActive());
        document.setIsDeleted(acquisitionType.getIsDeleted());
        document.setAffectsInventory(acquisitionType.getAffectsInventory());
        document.setCompanyOid(acquisitionType.getCompanyOid() != null
                ? acquisitionType.getCompanyOid().value() : null);
        document.setCreatedDate(acquisitionType.getCreatedDate());
        document.setUpdatedDate(acquisitionType.getUpdatedDate());
        return document;
    }

    /**
     * Maps an acquisition type document to an entity.
     *
     * @param document Acquisition type document.
     * @return Acquisition type entity.
     */
    public AcquisitionType toEntity(AcquisitionTypeDocument document) {
        return AcquisitionType.builder()
                .id(document.getId())
                .name(document.getName())
                .description(document.getDescription())
                .byUserOid(document.getByUserOid())
                .updatedByUserOid(document.getUpdatedByUserOid())
                .isActive(document.getIsActive())
                .isDeleted(document.getIsDeleted())
                .affectsInventory(document.getAffectsInventory())
                .companyOid(document.getCompanyOid() != null && !document.getCompanyOid().isBlank()
                        ? CompanyOid.of(document.getCompanyOid()) : null)
                .createdDate(document.getCreatedDate())
                .updatedDate(document.getUpdatedDate())
                .build();
    }
}
