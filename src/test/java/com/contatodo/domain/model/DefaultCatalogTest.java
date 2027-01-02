package com.contatodo.domain.model;

import com.contatodo.domain.entities.PaymentMethod;
import com.contatodo.domain.entities.UnitOfMeasure;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the single-default invariant held by {@link DefaultCatalog}.
 */
class DefaultCatalogTest {

    @Test
    void clearsOnlyTheOtherDefaultPaymentMethods() {
        PaymentMethod target = paymentMethod("pm-2", true);
        PaymentMethod previousDefault = paymentMethod("pm-1", true);
        PaymentMethod plain = paymentMethod("pm-3", false);

        List<PaymentMethod> cleared = DefaultCatalog.of(List.of(target, previousDefault, plain))
                .defaultsToClearFor(target);

        assertEquals(List.of("pm-1"), cleared.stream().map(PaymentMethod::getId).toList());
        assertFalse(cleared.get(0).getIsDefault());
        assertTrue(target.isDefault());
    }

    @Test
    void clearsOnlyTheOtherDefaultUnitsOfMeasure() {
        UnitOfMeasure target = unit("u-2", true);
        UnitOfMeasure previousDefault = unit("u-1", true);
        UnitOfMeasure plain = unit("u-3", false);

        List<UnitOfMeasure> cleared = DefaultCatalog.of(List.of(target, previousDefault, plain))
                .defaultsToClearFor(target);

        assertEquals(List.of("u-1"), cleared.stream().map(UnitOfMeasure::getId).toList());
        assertFalse(cleared.get(0).getIsDefault());
        assertTrue(target.isDefault());
    }

    @Test
    void clearsNothingWhenTargetIsNotDefault() {
        PaymentMethod target = paymentMethod("pm-2", false);

        assertTrue(DefaultCatalog.of(List.of(paymentMethod("pm-1", true), target))
                .defaultsToClearFor(target).isEmpty());
    }

    @Test
    void treatsUnpersistedSiblingsAsOtherDefaults() {
        PaymentMethod target = paymentMethod("pm-2", true);
        PaymentMethod unpersistedDefault = paymentMethod(null, true);

        List<PaymentMethod> cleared = DefaultCatalog.of(List.of(target, unpersistedDefault))
                .defaultsToClearFor(target);

        assertEquals(1, cleared.size());
        assertFalse(cleared.get(0).getIsDefault());
    }

    private PaymentMethod paymentMethod(String id, boolean isDefault) {
        return PaymentMethod.builder()
                .id(id)
                .name(id == null ? "Pending" : "Method " + id)
                .isDefault(isDefault)
                .build();
    }

    private UnitOfMeasure unit(String id, boolean isDefault) {
        return UnitOfMeasure.builder()
                .id(id)
                .name("Unit " + id)
                .abrev(id)
                .isDefault(isDefault)
                .build();
    }
}
