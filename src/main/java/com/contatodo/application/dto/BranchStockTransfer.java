package com.contatodo.application.dto;

/**
 * Stock movement instruction between two branches of a product.
 *
 * <p>Used by the bulk product update methods so a transfer module can move
 * quantities without knowing how products are persisted. The quantity is
 * always expressed in base units.</p>
 *
 * @param productOid Product identifier.
 * @param originBranchOid Branch the stock is taken from.
 * @param destinationBranchOid Branch the stock is moved to.
 * @param quantity Quantity to move, in base units.
 * @param originBranchName Display name used when the origin assignment is recreated on revert.
 * @param destinationBranchName Display name used when the destination assignment is created.
 */
public record BranchStockTransfer(
        String productOid,
        String originBranchOid,
        String destinationBranchOid,
        Integer quantity,
        String originBranchName,
        String destinationBranchName
) {
}
