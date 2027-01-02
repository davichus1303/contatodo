package com.contatodo.adapters.outbound.persistence.mapper;

import com.contatodo.adapters.outbound.persistence.document.PaymentMethodDocument;
import com.contatodo.domain.entities.PaymentMethod;
import org.springframework.stereotype.Component;

/**
 * Mapper between {@link PaymentMethod} domain entities and MongoDB payment method documents.
 */
@Component
public class PaymentMethodPersistenceMapper implements PersistenceMapper<PaymentMethodDocument, PaymentMethod> {

    /**
     * Maps a payment method entity to a document.
     *
     * @param paymentMethod Payment method entity.
     * @return Payment method document.
     */
    public PaymentMethodDocument toDocument(PaymentMethod paymentMethod) {
        PaymentMethodDocument document = new PaymentMethodDocument();
        document.setId(paymentMethod.getId());
        document.setName(paymentMethod.getName());
        document.setDescription(paymentMethod.getDescription());
        document.setCompanyOid(paymentMethod.getCompanyOid());
        document.setCreatedDate(paymentMethod.getCreatedDate());
        document.setUpdatedDate(paymentMethod.getUpdatedDate());
        document.setByUserOid(paymentMethod.getByUserOid());
        document.setIsDelete(paymentMethod.getIsDelete());
        document.setIsActive(paymentMethod.getIsActive());
        document.setIsDefault(paymentMethod.getIsDefault());
        return document;
    }

    /**
     * Maps a payment method document to an entity.
     *
     * @param document Payment method document.
     * @return Payment method entity.
     */
    public PaymentMethod toEntity(PaymentMethodDocument document) {
        return PaymentMethod.builder()
                .id(document.getId())
                .name(document.getName())
                .description(document.getDescription())
                .companyOid(document.getCompanyOid())
                .createdDate(document.getCreatedDate())
                .updatedDate(document.getUpdatedDate())
                .byUserOid(document.getByUserOid())
                .isDelete(document.getIsDelete())
                .isActive(document.getIsActive())
                .isDefault(document.getIsDefault())
                .build();
    }
}
