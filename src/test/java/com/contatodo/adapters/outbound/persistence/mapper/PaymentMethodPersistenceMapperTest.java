package com.contatodo.adapters.outbound.persistence.mapper;

import com.contatodo.adapters.outbound.persistence.document.PaymentMethodDocument;
import com.contatodo.domain.entities.PaymentMethod;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link PaymentMethodPersistenceMapper}.
 */
class PaymentMethodPersistenceMapperTest {

    private final PaymentMethodPersistenceMapper mapper = new PaymentMethodPersistenceMapper();

    @Test
    void toDocumentCopiesEveryField() {
        PaymentMethod paymentMethod = paymentMethod();

        PaymentMethodDocument document = mapper.toDocument(paymentMethod);

        assertEquals("pm-1", document.getId());
        assertEquals("Cash", document.getName());
        assertEquals("Cash payment", document.getDescription());
        assertEquals("company-1", document.getCompanyOid());
        assertEquals(paymentMethod.getCreatedDate(), document.getCreatedDate());
        assertEquals(paymentMethod.getUpdatedDate(), document.getUpdatedDate());
        assertEquals("user-1", document.getByUserOid());
        assertFalse(document.getIsDelete());
        assertTrue(document.getIsActive());
        assertFalse(document.getIsDefault());
    }

    @Test
    void toEntityCopiesEveryField() {
        PaymentMethod paymentMethod = paymentMethod();
        PaymentMethodDocument document = mapper.toDocument(paymentMethod);

        PaymentMethod mapped = mapper.toEntity(document);

        assertEquals("pm-1", mapped.getId());
        assertEquals("Cash", mapped.getName());
        assertEquals("Cash payment", mapped.getDescription());
        assertEquals("company-1", mapped.getCompanyOid());
        assertEquals(paymentMethod.getCreatedDate(), mapped.getCreatedDate());
        assertEquals(paymentMethod.getUpdatedDate(), mapped.getUpdatedDate());
        assertEquals("user-1", mapped.getByUserOid());
        assertFalse(mapped.getIsDelete());
        assertTrue(mapped.getIsActive());
        assertFalse(mapped.getIsDefault());
    }

    @Test
    void documentRoundTripKeepsIsDefault() {
        PaymentMethod paymentMethod = PaymentMethod.builder()
                .id("pm-1")
                .name("Cash")
                .companyOid("company-1")
                .isDelete(false)
                .isActive(true)
                .isDefault(true)
                .build();

        PaymentMethodDocument document = mapper.toDocument(paymentMethod);
        PaymentMethod mapped = mapper.toEntity(document);

        assertTrue(document.getIsDefault());
        assertTrue(mapped.getIsDefault());
    }

    private PaymentMethod paymentMethod() {
        LocalDateTime createdDate = LocalDateTime.of(2024, 1, 1, 10, 0);
        return PaymentMethod.builder()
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
    }
}
