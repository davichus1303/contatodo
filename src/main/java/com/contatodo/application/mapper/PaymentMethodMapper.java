package com.contatodo.application.mapper;

import com.contatodo.application.dto.request.CreatePaymentMethodRequest;
import com.contatodo.application.dto.request.UpdatePaymentMethodRequest;
import com.contatodo.application.dto.response.PaymentMethodResponse;
import com.contatodo.application.dto.response.PaymentMethodReferenceResponse;
import com.contatodo.domain.entities.PaymentMethod;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Mapper for payment method entities and DTOs.
 */
@Component
public class PaymentMethodMapper implements ResponseMapper<PaymentMethod, PaymentMethodResponse> {

    /**
     * Maps a create request to a domain entity.
     *
     * @param request Create payment method request.
     * @param companyOid Owning company identifier.
     * @param byUserOid Identifier of the user that creates it.
     * @return Payment method entity.
     */
    public PaymentMethod toEntity(CreatePaymentMethodRequest request, String companyOid, String byUserOid) {
        LocalDateTime now = LocalDateTime.now();
        return PaymentMethod.builder()
                .name(request.getName())
                .description(request.getDescription())
                .companyOid(companyOid)
                .createdDate(now)
                .updatedDate(now)
                .byUserOid(byUserOid)
                .isDelete(false)
                .isActive(true)
                .isDefault(request.getIsDefault() != null ? request.getIsDefault() : false)
                .build();
    }

    /**
     * Maps a payment method entity to a response DTO.
     *
     * @param paymentMethod Payment method entity.
     * @return Payment method response.
     */
    public PaymentMethodResponse toResponse(PaymentMethod paymentMethod) {
        PaymentMethodResponse response = new PaymentMethodResponse();
        response.setId(paymentMethod.getId());
        response.setName(paymentMethod.getName());
        response.setDescription(paymentMethod.getDescription());
        response.setCompanyOid(paymentMethod.getCompanyOid());
        response.setCreatedDate(paymentMethod.getCreatedDate());
        response.setUpdatedDate(paymentMethod.getUpdatedDate());
        response.setByUserOid(paymentMethod.getByUserOid());
        response.setIsDeleted(paymentMethod.getIsDelete());
        response.setIsActive(paymentMethod.getIsActive());
        response.setIsDefault(paymentMethod.getIsDefault());
        return response;
    }

    /**
     * Maps a payment method entity to a lightweight reference response.
     *
     * @param paymentMethod Payment method entity.
     * @return Payment method reference with only the identifier and name.
     */
    public PaymentMethodReferenceResponse toReferenceResponse(PaymentMethod paymentMethod) {
        PaymentMethodReferenceResponse response = new PaymentMethodReferenceResponse();
        response.setOid(paymentMethod.getId());
        response.setName(paymentMethod.getName());
        return response;
    }

    /**
     * Produces an updated copy of an existing payment method applying request changes.
     *
     * <p>Only the fields present in the request are applied; a null field keeps
     * the current value. The identifier, the logical delete flag, the creation
     * date and the creator are never changed. Every update refreshes the
     * update date.</p>
     *
     * @param existing Current persisted payment method.
     * @param request Update payment method request.
     * @param companyOid Owning company identifier to persist.
     * @return New immutable payment method instance with the changes applied.
     */
    public PaymentMethod applyUpdate(PaymentMethod existing, UpdatePaymentMethodRequest request, String companyOid) {
        return PaymentMethod.builder()
                .id(existing.getId())
                .name(request.getName() != null ? request.getName() : existing.getName())
                .description(request.getDescription() != null ? request.getDescription() : existing.getDescription())
                .companyOid(companyOid)
                .createdDate(existing.getCreatedDate())
                .updatedDate(LocalDateTime.now())
                .byUserOid(existing.getByUserOid())
                .isDelete(existing.getIsDelete())
                .isActive(request.getIsActive() != null ? request.getIsActive() : existing.getIsActive())
                .isDefault(request.getIsDefault() != null ? request.getIsDefault() : existing.getIsDefault())
                .build();
    }
}
