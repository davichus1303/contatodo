package com.contatodo.domain.entities;

import com.contatodo.domain.exception.InvalidEntityStateException;
import com.contatodo.domain.model.ProductBranch;
import com.contatodo.shared.constants.ProductConstants;
import com.contatodo.shared.constants.SaleConstants;
import com.contatodo.shared.exceptions.InsufficientStockException;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the {@link Product} aggregate invariants.
 */
class ProductTest {

    private Product productWithStock(int stock) {
        return Product.builder()
                .name("Cafe")
                .stock(stock)
                .code("1")
                .realCost(10.0)
                .unitRealCost(10.0)
                .unitPublicCost(15.0)
                .isActive(true)
                .byUserOid("user-1")
                .build();
    }

    @Test
    void buildRejectsMissingName() {
        Exception exception = assertThrows(
                com.contatodo.domain.exception.InvalidEntityStateException.class,
                () -> Product.builder().stock(1).build()
        );
        assertEquals(ProductConstants.PRODUCT_NAME_REQUIRED, exception.getMessage());
    }

    @Test
    void decreaseStockSubtractsRequestedQuantity() {
        Product updated = productWithStock(10).decreaseStock(4);
        assertEquals(6, updated.getStock());
    }

    @Test
    void decreaseStockRejectsZeroStock() {
        InsufficientStockException exception = assertThrows(
                InsufficientStockException.class,
                () -> productWithStock(0).decreaseStock(1)
        );
        assertEquals(SaleConstants.PRODUCT_OUT_OF_STOCK, exception.getMessage());
    }

    @Test
    void decreaseStockRejectsQuantityAboveStock() {
        InsufficientStockException exception = assertThrows(
                InsufficientStockException.class,
                () -> productWithStock(3).decreaseStock(5)
        );
        assertEquals(SaleConstants.INSUFFICIENT_STOCK, exception.getMessage());
    }

    @Test
    void decreaseStockWithBranchSubtractsFromStockAndBranchQuantity() {
        Product updated = productWithBranch(10, 6).decreaseStock(4, "branch-1");

        assertEquals(6, updated.getStock());
        assertEquals(List.of(new ProductBranch("branch-1", "Centro", 2)), updated.getBranches());
    }

    @Test
    void decreaseStockWithoutBranchOnlySubtractsFromStock() {
        Product updated = productWithBranch(10, 6).decreaseStock(4, null);

        assertEquals(6, updated.getStock());
        assertEquals(List.of(new ProductBranch("branch-1", "Centro", 6)), updated.getBranches());
    }

    @Test
    void decreaseStockWithBlankBranchOnlySubtractsFromStock() {
        Product updated = productWithBranch(10, 6).decreaseStock(4, "  ");

        assertEquals(6, updated.getStock());
        assertEquals(List.of(new ProductBranch("branch-1", "Centro", 6)), updated.getBranches());
    }

    @Test
    void decreaseStockWithBranchRejectsProductWithoutBranches() {
        com.contatodo.domain.exception.InvalidEntityStateException exception = assertThrows(
                com.contatodo.domain.exception.InvalidEntityStateException.class,
                () -> productWithStock(10).decreaseStock(1, "branch-1")
        );

        assertEquals(SaleConstants.PRODUCT_WITHOUT_BRANCHES, exception.getMessage());
    }

    @Test
    void decreaseStockWithUnknownBranchRejectsTheTransition() {
        com.contatodo.domain.exception.InvalidEntityStateException exception = assertThrows(
                com.contatodo.domain.exception.InvalidEntityStateException.class,
                () -> productWithBranch(10, 6).decreaseStock(1, "branch-missing")
        );

        assertEquals(SaleConstants.PRODUCT_BRANCH_NOT_ASSIGNED, exception.getMessage());
    }

    @Test
    void decreaseStockWithBranchRejectsQuantityAboveBranchQuantity() {
        InsufficientStockException exception = assertThrows(
                InsufficientStockException.class,
                () -> productWithBranch(10, 2).decreaseStock(3, "branch-1")
        );

        assertEquals(SaleConstants.INSUFFICIENT_BRANCH_STOCK, exception.getMessage());
    }

    @Test
    void decreaseStockWithBranchKeepsTheOtherBranchesUntouched() {
        Product product = Product.builder()
                .name("Cafe")
                .stock(10)
                .realCost(10.0)
                .unitRealCost(10.0)
                .unitPublicCost(15.0)
                .branches(List.of(
                        new ProductBranch("branch-1", "Centro", 6),
                        new ProductBranch("branch-2", "Norte", 4)
                ))
                .build();

        Product updated = product.decreaseStock(2, "branch-2");

        assertEquals(8, updated.getStock());
        assertEquals(List.of(
                new ProductBranch("branch-1", "Centro", 6),
                new ProductBranch("branch-2", "Norte", 2)
        ), updated.getBranches());
    }

    private Product productWithBranch(int stock, int branchQuantity) {
        return Product.builder()
                .name("Cafe")
                .stock(stock)
                .realCost(10.0)
                .unitRealCost(10.0)
                .unitPublicCost(15.0)
                .branches(List.of(new ProductBranch("branch-1", "Centro", branchQuantity)))
                .build();
    }

    @Test
    void replenishAddsAcquiredQuantity() {
        Product updated = productWithStock(7).replenish(5);
        assertEquals(12, updated.getStock());
    }

    @Test
    void replenishTreatsNullStockAsZero() {
        Product base = Product.builder()
                .name("Cafe")
                .stock(null)
                .code("2")
                .realCost(1.0)
                .byUserOid("user-1")
                .build();
        assertEquals(5, base.replenish(5).getStock());
    }

    @Test
    void replenishBranchesAddsToStockAndBranchQuantities() {
        Product updated = productWithBranch(4, 4).replenishBranches(List.of(
                new ProductBranch("branch-1", "Centro", 6)
        ));

        assertEquals(10, updated.getStock());
        assertEquals(
                List.of(new ProductBranch("branch-1", "Centro", 10)),
                updated.getBranches()
        );
    }

    @Test
    void replenishBranchesAddsANewBranchAssignment() {
        Product updated = productWithBranch(4, 4).replenishBranches(List.of(
                new ProductBranch("branch-2", "Norte", 6)
        ));

        assertEquals(10, updated.getStock());
        assertEquals(
                List.of(
                        new ProductBranch("branch-1", "Centro", 4),
                        new ProductBranch("branch-2", "Norte", 6)
                ),
                updated.getBranches()
        );
    }

    @Test
    void replenishBranchesDistributesTheQuantityAcrossBranches() {
        Product product = Product.builder()
                .name("Cafe")
                .stock(10)
                .realCost(10.0)
                .unitRealCost(10.0)
                .unitPublicCost(15.0)
                .branches(List.of(
                        new ProductBranch("branch-1", "Centro", 6),
                        new ProductBranch("branch-2", "Norte", 4)
                ))
                .build();

        Product updated = product.replenishBranches(List.of(
                new ProductBranch("branch-1", "Centro", 3),
                new ProductBranch("branch-2", "Norte", 2),
                new ProductBranch("branch-3", "Sur", 1)
        ));

        assertEquals(16, updated.getStock());
        assertEquals(
                List.of(
                        new ProductBranch("branch-1", "Centro", 9),
                        new ProductBranch("branch-2", "Norte", 6),
                        new ProductBranch("branch-3", "Sur", 1)
                ),
                updated.getBranches()
        );
    }

    @Test
    void replenishBranchesMergesRepeatedAdditionsToTheSameBranch() {
        Product updated = productWithStock(0).replenishBranches(List.of(
                new ProductBranch("branch-1", "Centro", 3),
                new ProductBranch("branch-1", "Centro", 2)
        ));

        assertEquals(5, updated.getStock());
        assertEquals(
                List.of(new ProductBranch("branch-1", "Centro", 5)),
                updated.getBranches()
        );
    }

    @Test
    void replenishBranchesWithAnEmptyListOnlyAddsNoStock() {
        Product updated = productWithBranch(4, 4).replenishBranches(List.of());

        assertEquals(4, updated.getStock());
        assertEquals(List.of(new ProductBranch("branch-1", "Centro", 4)), updated.getBranches());
    }

    @Test
    void replenishBranchesRejectsWhenBranchSumDoesNotMatchStock() {
        InvalidEntityStateException exception = assertThrows(
                InvalidEntityStateException.class,
                () -> productWithStock(4).replenishBranches(List.of(
                        new ProductBranch("branch-1", "Centro", 6)
                ))
        );

        assertEquals(ProductConstants.PRODUCT_BRANCH_STOCK_MISMATCH, exception.getMessage());
    }

    @Test
    void withAverageUnitRealCostKeepsTotalConsistent() {
        Product updated = productWithStock(4).withAverageUnitRealCost(12.5);
        assertEquals(12.5, updated.getUnitRealCost());
        assertEquals(50.0, updated.getRealCost());
    }

    @Test
    void buildAcceptsAPositivePackSize() {
        Product product = Product.builder()
                .name("Cafe")
                .packSize(12)
                .build();

        assertEquals(12, product.getPackSize());
    }

    @Test
    void buildRejectsANonPositivePackSize() {
        Exception exception = assertThrows(
                com.contatodo.domain.exception.InvalidEntityStateException.class,
                () -> Product.builder().name("Cafe").packSize(0).build()
        );
        assertEquals(ProductConstants.PRODUCT_PACK_SIZE_INVALID, exception.getMessage());
    }

    @Test
    void withPackSizeUpdatesThePackSizeAndPreservesTheRest() {
        Product product = productWithStock(10).withPackSize(24);

        assertEquals(24, product.getPackSize());
        assertEquals(10, product.getStock());
        assertEquals("Cafe", product.getName());
    }

    @Test
    void withPackSizeIgnoresANullValue() {
        Product product = productWithStock(10);

        assertSame(product, product.withPackSize(null));
    }

    @Test
    void withUnitOfMeasuresUpdatesTheUnitsAndPreservesTheRest() {
        Product product = productWithStock(10).withUnitOfMeasures(List.of("uom-1", "uom-2"));

        assertEquals(List.of("uom-1", "uom-2"), product.getUnitOfMeasures());
        assertEquals(10, product.getStock());
        assertEquals("Cafe", product.getName());
    }

    @Test
    void withUnitOfMeasuresIgnoresAnEmptySelection() {
        Product product = productWithStock(10);

        assertSame(product, product.withUnitOfMeasures(null));
        assertSame(product, product.withUnitOfMeasures(List.of()));
    }

    @Test
    void buildRejectsNegativeStock() {
        Exception exception = assertThrows(
                com.contatodo.domain.exception.InvalidEntityStateException.class,
                () -> Product.builder().name("Cafe").stock(-1).build()
        );
        assertEquals(ProductConstants.PRODUCT_STOCK_INVALID, exception.getMessage());
    }

    @Test
    void buildDefaultsUnitOfMeasuresToAnEmptyList() {
        Product product = Product.builder().name("Cafe").build();

        assertTrue(product.getUnitOfMeasures().isEmpty());
    }

    @Test
    void buildCopiesUnitOfMeasuresDefensively() {
        List<String> units = new ArrayList<>(List.of("uom-1", "uom-2"));
        Product product = Product.builder()
                .name("Cafe")
                .unitOfMeasures(units)
                .build();

        units.add("uom-3");

        assertEquals(List.of("uom-1", "uom-2"), product.getUnitOfMeasures());
        assertThrows(
                UnsupportedOperationException.class,
                () -> product.getUnitOfMeasures().add("uom-4")
        );
    }

    @Test
    void buildTrimsBarcode() {
        Product product = Product.builder()
                .name("Cafe")
                .barcode("  7501234567890  ")
                .build();

        assertEquals("7501234567890", product.getBarcode());
    }

    @Test
    void buildCollapsesBlankBarcodeToNull() {
        Product product = Product.builder()
                .name("Cafe")
                .barcode("   ")
                .build();

        assertNull(product.getBarcode());
    }

    @Test
    void stockTransitionsPreserveBarcode() {
        Product product = Product.builder()
                .name("Cafe")
                .barcode("7501234567890")
                .stock(4)
                .realCost(10.0)
                .unitRealCost(10.0)
                .unitPublicCost(15.0)
                .build();

        assertEquals("7501234567890", product.replenish(2).getBarcode());
        assertEquals("7501234567890", product.decreaseStock(1).getBarcode());
        assertEquals("7501234567890", product.withUnitPublicCost(20.0).getBarcode());
    }

    @Test
    void stockTransitionsPreserveUnitOfMeasures() {
        Product product = Product.builder()
                .name("Cafe")
                .unitOfMeasures(List.of("uom-1"))
                .stock(4)
                .realCost(10.0)
                .unitRealCost(10.0)
                .unitPublicCost(15.0)
                .build();

        assertEquals(List.of("uom-1"), product.replenish(2).getUnitOfMeasures());
        assertEquals(List.of("uom-1"), product.decreaseStock(1).getUnitOfMeasures());
        assertEquals(List.of("uom-1"), product.withUnitPublicCost(20.0).getUnitOfMeasures());
        assertEquals(List.of("uom-1"), product.withAverageUnitRealCost(12.0).getUnitOfMeasures());
    }

    @Test
    void buildDefaultsBranchesToAnEmptyList() {
        Product product = Product.builder().name("Cafe").build();

        assertTrue(product.getBranches().isEmpty());
    }

    @Test
    void buildCopiesBranchesDefensively() {
        List<ProductBranch> branches = new ArrayList<>(List.of(new ProductBranch("branch-1", "Centro", 4)));
        Product product = Product.builder()
                .name("Cafe")
                .branches(branches)
                .build();

        branches.add(new ProductBranch("branch-2", "Norte", 1));

        assertEquals(List.of(new ProductBranch("branch-1", "Centro", 4)), product.getBranches());
        assertThrows(
                UnsupportedOperationException.class,
                () -> product.getBranches().add(new ProductBranch("branch-2", "Norte", 1))
        );
    }

    @Test
    void stockTransitionsPreserveBranches() {
        Product product = Product.builder()
                .name("Cafe")
                .stock(4)
                .realCost(10.0)
                .unitRealCost(10.0)
                .unitPublicCost(15.0)
                .branches(List.of(new ProductBranch("branch-1", "Centro", 4)))
                .build();

        assertEquals(List.of(new ProductBranch("branch-1", "Centro", 4)), product.replenish(2).getBranches());
        assertEquals(List.of(new ProductBranch("branch-1", "Centro", 4)), product.decreaseStock(1).getBranches());
        assertEquals(
                List.of(new ProductBranch("branch-1", "Centro", 4)),
                product.withAverageUnitRealCost(12.0).getBranches()
        );
    }

    @Test
    void transferBranchQuantityMovesStockBetweenBranches() {
        Product product = Product.builder()
                .name("Cafe")
                .stock(10)
                .realCost(10.0)
                .unitRealCost(10.0)
                .unitPublicCost(15.0)
                .branches(List.of(
                        new ProductBranch("branch-1", "Centro", 6),
                        new ProductBranch("branch-2", "Norte", 4)
                ))
                .build();

        Product updated = product.transferBranchQuantity("branch-1", "branch-2", 3, "Norte");

        assertEquals(10, updated.getStock());
        assertEquals(List.of(
                new ProductBranch("branch-1", "Centro", 3),
                new ProductBranch("branch-2", "Norte", 7)
        ), updated.getBranches());
    }

    @Test
    void transferBranchQuantityAppendsTheDestinationAssignment() {
        Product updated = productWithBranch(6, 6)
                .transferBranchQuantity("branch-1", "branch-2", 2, "Norte");

        assertEquals(6, updated.getStock());
        assertEquals(List.of(
                new ProductBranch("branch-1", "Centro", 4),
                new ProductBranch("branch-2", "Norte", 2)
        ), updated.getBranches());
    }

    @Test
    void transferBranchQuantityRejectsInsufficientOriginStock() {
        Product product = productWithBranch(4, 4);

        InsufficientStockException exception = assertThrows(
                InsufficientStockException.class,
                () -> product.transferBranchQuantity("branch-1", "branch-2", 5, "Norte")
        );
        assertEquals(SaleConstants.INSUFFICIENT_BRANCH_STOCK, exception.getMessage());
    }

    @Test
    void transferBranchQuantityRejectsUnassignedOriginBranch() {
        Product product = productWithBranch(4, 4);

        InvalidEntityStateException exception = assertThrows(
                InvalidEntityStateException.class,
                () -> product.transferBranchQuantity("branch-9", "branch-2", 1, "Norte")
        );
        assertEquals(SaleConstants.PRODUCT_BRANCH_NOT_ASSIGNED, exception.getMessage());
    }

    @Test
    void revertBranchTransferRestoresTheOriginAndDebitsTheDestination() {
        Product product = Product.builder()
                .name("Cafe")
                .stock(10)
                .realCost(10.0)
                .unitRealCost(10.0)
                .unitPublicCost(15.0)
                .branches(List.of(
                        new ProductBranch("branch-1", "Centro", 3),
                        new ProductBranch("branch-2", "Norte", 7)
                ))
                .build();

        Product updated = product.revertBranchTransfer("branch-1", "branch-2", 3, "Centro");

        assertEquals(10, updated.getStock());
        assertEquals(List.of(
                new ProductBranch("branch-1", "Centro", 6),
                new ProductBranch("branch-2", "Norte", 4)
        ), updated.getBranches());
    }

    @Test
    void revertBranchTransferRecreatesAMissingOriginAssignment() {
        Product updated = productWithBranch(4, 4)
                .revertBranchTransfer("branch-9", "branch-1", 2, "Sur");

        assertEquals(List.of(
                new ProductBranch("branch-1", "Centro", 2),
                new ProductBranch("branch-9", "Sur", 2)
        ), updated.getBranches());
    }

    @Test
    void revertBranchTransferNeverDropsTheDestinationBelowZero() {
        Product product = productWithBranch(4, 4);

        Product updated = product.revertBranchTransfer("branch-9", "branch-1", 6, "Sur");

        assertEquals(List.of(
                new ProductBranch("branch-1", "Centro", 0),
                new ProductBranch("branch-9", "Sur", 6)
        ), updated.getBranches());
    }
}
