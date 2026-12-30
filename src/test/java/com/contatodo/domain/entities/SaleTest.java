package com.contatodo.domain.entities;

import com.contatodo.domain.model.Money;
import com.contatodo.shared.constants.SaleConstants;
import com.contatodo.shared.exceptions.SaleWithoutProfitException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for the {@link Sale} factory invariants.
 */
class SaleTest {

    private SaleProduct product(String productOid, String name, int quantity, double partialPrice) {
        return SaleProduct.builder()
                .productOid(productOid)
                .productName(name)
                .quantity(quantity)
                .unitOfMeasureOid("uom-1")
                .partialPrice(partialPrice)
                .unitRealCost(Money.of(10.0))
                .unitPublicCost(Money.of(15.0))
                .build();
    }

    @Test
    void placeCreatesProfitableSaleWithEveryProductLine() {
        Sale sale = Sale.place(
                1L,
                List.of(product("product-1", "Cafe", 2, 40.0), product("product-2", "Azucar", 1, 20.0)),
                "user-1",
                "first sale",
                null
        );

        assertEquals(1L, sale.getSaleNumber());
        assertEquals(
                List.of("product-1", "product-2"),
                sale.getProducts().stream().map(line -> line.getProductOid()).toList()
        );
        assertEquals(2, sale.getProducts().size());
        assertEquals("Cafe", sale.getProducts().get(0).getProductName());
        assertEquals(60.0, sale.getTotalSalePrice());
        assertEquals(30.0, sale.getTotalCost());
        assertEquals(45.0, sale.getOriginalTotalPrice());
        assertEquals("user-1", sale.getUserOid());
        assertEquals("user-1", sale.getByUserOid());
        assertEquals(Boolean.FALSE, sale.getIsDeleted());
    }

    @Test
    void builderFillsUserOidFromTheLegacyByUserOidField() {
        Sale sale = Sale.builder()
                .products(List.of(product("product-1", "Cafe", 1, 20.0)))
                .byUserOid("user-1")
                .build();

        assertEquals("user-1", sale.getUserOid());
        assertEquals("user-1", sale.getByUserOid());
    }

    @Test
    void builderFillsByUserOidFromTheNewUserOidField() {
        Sale sale = Sale.builder()
                .products(List.of(product("product-1", "Cafe", 1, 20.0)))
                .userOid("user-1")
                .build();

        assertEquals("user-1", sale.getUserOid());
        assertEquals("user-1", sale.getByUserOid());
    }

    @Test
    void placeRejectsBreakEvenSale() {
        SaleWithoutProfitException exception = assertThrows(
                SaleWithoutProfitException.class,
                () -> Sale.place(
                        1L,
                        List.of(product("product-1", "Cafe", 2, 20.0)),
                        "user-1",
                        null,
                        null
                )
        );
        assertEquals(SaleConstants.SALE_WITHOUT_PROFIT, exception.getMessage());
    }

    @Test
    void placeRejectsLossSale() {
        assertThrows(
                SaleWithoutProfitException.class,
                () -> Sale.place(
                        1L,
                        List.of(product("product-1", "Cafe", 2, 15.0)),
                        "user-1",
                        null,
                        null
                )
        );
    }

    @Test
    void builderRejectsMissingProducts() {
        assertThrows(com.contatodo.domain.exception.InvalidEntityStateException.class,
                () -> Sale.builder().byUserOid("u").build());
    }

    @Test
    void builderRejectsANonPositiveLineQuantity() {
        assertThrows(com.contatodo.domain.exception.InvalidEntityStateException.class,
                () -> Sale.builder()
                        .products(List.of(product("p", "Cafe", 0, 10.0)))
                        .byUserOid("u")
                        .build());
    }

    @Test
    void placeWithBranchStoresTrimmedBranchAndBlankNormalizesToNull() {
        Sale withBranch = Sale.place(
                1L,
                List.of(product("product-1", "Cafe", 2, 40.0)),
                "user-1",
                null,
                null,
                null,
                "  branch-1  "
        );
        Sale blankBranch = Sale.place(
                2L,
                List.of(product("product-1", "Cafe", 2, 40.0)),
                "user-1",
                null,
                null,
                null,
                "   "
        );

        assertEquals("branch-1", withBranch.getBranchOid());
        assertNull(blankBranch.getBranchOid());
    }
}
