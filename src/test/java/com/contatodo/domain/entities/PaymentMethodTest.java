package com.contatodo.domain.entities;

import com.contatodo.domain.exception.InvalidEntityStateException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link PaymentMethod} invariants and transitions.
 */
class PaymentMethodTest {

    private PaymentMethod validPaymentMethod() {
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

    @Test
    void buildsWithAllAttributes() {
        PaymentMethod paymentMethod = validPaymentMethod();

        assertEquals("pm-1", paymentMethod.getId());
        assertEquals("Cash", paymentMethod.getName());
        assertEquals("Cash payment", paymentMethod.getDescription());
        assertEquals("company-1", paymentMethod.getCompanyOid());
        assertEquals(LocalDateTime.of(2024, 1, 1, 10, 0), paymentMethod.getCreatedDate());
        assertEquals("user-1", paymentMethod.getByUserOid());
        assertFalse(paymentMethod.getIsDelete());
        assertTrue(paymentMethod.getIsActive());
        assertFalse(paymentMethod.getIsDefault());
    }

    @Test
    void rejectsMissingName() {
        assertThrows(InvalidEntityStateException.class, () -> PaymentMethod.builder()
                .name(" ")
                .build());
    }

    @Test
    void allowsMissingOptionalFields() {
        PaymentMethod paymentMethod = PaymentMethod.builder()
                .name("Cash")
                .build();

        assertNull(paymentMethod.getDescription());
        assertNull(paymentMethod.getCompanyOid());
        assertNull(paymentMethod.getIsDelete());
        assertNull(paymentMethod.getIsActive());
        assertFalse(paymentMethod.getIsDefault());
    }

    @Test
    void buildDefaultsIsDefaultToFalseWhenNull() {
        PaymentMethod paymentMethod = PaymentMethod.builder()
                .name("Cash")
                .isDefault(null)
                .build();

        assertFalse(paymentMethod.getIsDefault());
    }

    @Test
    void markDeletedSetsTheDeleteFlagAndRefreshesTheUpdateDate() {
        PaymentMethod paymentMethod = validPaymentMethod();

        PaymentMethod deleted = paymentMethod.markDeleted();

        assertEquals("pm-1", deleted.getId());
        assertEquals("Cash", deleted.getName());
        assertEquals("Cash payment", deleted.getDescription());
        assertEquals("company-1", deleted.getCompanyOid());
        assertEquals(paymentMethod.getCreatedDate(), deleted.getCreatedDate());
        assertEquals("user-1", deleted.getByUserOid());
        assertTrue(deleted.getIsDelete());
        assertFalse(deleted.getIsActive());
        assertFalse(deleted.getIsDefault());
        assertTrue(deleted.getUpdatedDate().isAfter(paymentMethod.getUpdatedDate()));
    }

    @Test
    void markDeletedClearsDefaultWhenPaymentMethodWasDefault() {
        LocalDateTime createdDate = LocalDateTime.of(2024, 1, 1, 10, 0);
        PaymentMethod paymentMethod = PaymentMethod.builder()
                .id("pm-1")
                .name("Cash")
                .companyOid("company-1")
                .createdDate(createdDate)
                .updatedDate(createdDate)
                .byUserOid("user-1")
                .isDelete(false)
                .isActive(true)
                .isDefault(true)
                .build();

        PaymentMethod deleted = paymentMethod.markDeleted();

        assertTrue(deleted.getIsDelete());
        assertFalse(deleted.getIsActive());
        assertFalse(deleted.getIsDefault());
    }

    @Test
    void clearDefaultReturnsSameInstanceWhenAlreadyNotDefault() {
        PaymentMethod paymentMethod = validPaymentMethod();

        PaymentMethod result = paymentMethod.clearDefault();

        assertTrue(result == paymentMethod);
    }

    @Test
    void clearDefaultReturnsNonDefaultCopyWhenDefault() {
        LocalDateTime createdDate = LocalDateTime.of(2024, 1, 1, 10, 0);
        PaymentMethod paymentMethod = PaymentMethod.builder()
                .id("pm-1")
                .name("Cash")
                .companyOid("company-1")
                .createdDate(createdDate)
                .updatedDate(createdDate)
                .byUserOid("user-1")
                .isDelete(false)
                .isActive(true)
                .isDefault(true)
                .build();

        PaymentMethod cleared = paymentMethod.clearDefault();

        assertFalse(cleared.getIsDefault());
        assertEquals("pm-1", cleared.getId());
        assertTrue(cleared.getIsActive());
        assertFalse(cleared.getIsDelete());
        assertTrue(cleared.getUpdatedDate().isAfter(paymentMethod.getUpdatedDate()));
    }
}
