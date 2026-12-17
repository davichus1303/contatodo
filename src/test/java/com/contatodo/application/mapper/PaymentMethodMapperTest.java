package com.contatodo.application.mapper;

import com.contatodo.application.dto.request.CreatePaymentMethodRequest;
import com.contatodo.application.dto.request.UpdatePaymentMethodRequest;
import com.contatodo.application.dto.response.PaymentMethodResponse;
import com.contatodo.domain.entities.PaymentMethod;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link PaymentMethodMapper}.
 */
class PaymentMethodMapperTest {

    private final PaymentMethodMapper mapper = new PaymentMethodMapper();

    @Test
    void toEntityMapsTheCreateRequestAndInitializesTheAuditFields() {
        CreatePaymentMethodRequest request = new CreatePaymentMethodRequest();
        request.setName("Cash");
        request.setDescription("Cash payment");

        PaymentMethod paymentMethod = mapper.toEntity(request, "company-1", "user-1");

        assertEquals("Cash", paymentMethod.getName());
        assertEquals("Cash payment", paymentMethod.getDescription());
        assertEquals("company-1", paymentMethod.getCompanyOid());
        assertEquals("user-1", paymentMethod.getByUserOid());
        assertNotNull(paymentMethod.getCreatedDate());
        assertEquals(paymentMethod.getCreatedDate(), paymentMethod.getUpdatedDate());
        assertFalse(paymentMethod.getIsDelete());
        assertTrue(paymentMethod.getIsActive());
        assertFalse(paymentMethod.getIsDefault());
    }

    @Test
    void toEntityUsesIsDefaultFromRequestWhenProvided() {
        CreatePaymentMethodRequest request = new CreatePaymentMethodRequest();
        request.setName("Cash");
        request.setIsDefault(true);

        PaymentMethod paymentMethod = mapper.toEntity(request, "company-1", "user-1");

        assertTrue(paymentMethod.getIsDefault());
    }

    @Test
    void toResponseCopiesEveryField() {
        LocalDateTime createdDate = LocalDateTime.of(2024, 1, 1, 10, 0);
        PaymentMethod paymentMethod = PaymentMethod.builder()
                .id("pm-1")
                .name("Cash")
                .description("Cash payment")
                .companyOid("company-1")
                .createdDate(createdDate)
                .updatedDate(createdDate)
                .byUserOid("user-1")
                .isDelete(false)
                .isActive(true)
                .isDefault(false)
                .build();

        PaymentMethodResponse response = mapper.toResponse(paymentMethod);

        assertEquals("pm-1", response.getId());
        assertEquals("Cash", response.getName());
        assertEquals("Cash payment", response.getDescription());
        assertEquals("company-1", response.getCompanyOid());
        assertEquals(createdDate, response.getCreatedDate());
        assertEquals(createdDate, response.getUpdatedDate());
        assertEquals("user-1", response.getByUserOid());
        assertFalse(response.getIsDeleted());
        assertTrue(response.getIsActive());
        assertFalse(response.getIsDefault());
    }

    @Test
    void applyUpdateOverridesTheEditableFieldsAndRefreshesTheUpdateDate() {
        LocalDateTime createdDate = LocalDateTime.of(2024, 1, 1, 10, 0);
        PaymentMethod existing = PaymentMethod.builder()
                .id("pm-1")
                .name("Cash")
                .description("Cash payment")
                .companyOid("company-1")
                .createdDate(createdDate)
                .updatedDate(createdDate)
                .byUserOid("user-1")
                .isDelete(false)
                .isActive(true)
                .isDefault(false)
                .build();
        UpdatePaymentMethodRequest request = new UpdatePaymentMethodRequest();
        request.setName("Card");
        request.setDescription("Card payment");
        request.setIsActive(false);
        request.setIsDefault(true);

        PaymentMethod updated = mapper.applyUpdate(existing, request, "company-2");

        assertEquals("pm-1", updated.getId());
        assertEquals("Card", updated.getName());
        assertEquals("Card payment", updated.getDescription());
        assertEquals("company-2", updated.getCompanyOid());
        assertEquals(createdDate, updated.getCreatedDate());
        assertEquals("user-1", updated.getByUserOid());
        assertFalse(updated.getIsDelete());
        assertFalse(updated.getIsActive());
        assertTrue(updated.getIsDefault());
        assertTrue(updated.getUpdatedDate().isAfter(createdDate));
    }

    @Test
    void applyUpdateKeepsTheExistingValuesWhenTheRequestFieldIsNull() {
        LocalDateTime createdDate = LocalDateTime.of(2024, 1, 1, 10, 0);
        PaymentMethod existing = PaymentMethod.builder()
                .id("pm-1")
                .name("Cash")
                .description("Cash payment")
                .companyOid("company-1")
                .createdDate(createdDate)
                .updatedDate(createdDate)
                .byUserOid("user-1")
                .isDelete(false)
                .isActive(true)
                .isDefault(true)
                .build();

        PaymentMethod updated = mapper.applyUpdate(existing, new UpdatePaymentMethodRequest(), "company-1");

        assertEquals("Cash", updated.getName());
        assertEquals("Cash payment", updated.getDescription());
        assertEquals("company-1", updated.getCompanyOid());
        assertFalse(updated.getIsDelete());
        assertTrue(updated.getIsActive());
        assertTrue(updated.getIsDefault());
    }
}
