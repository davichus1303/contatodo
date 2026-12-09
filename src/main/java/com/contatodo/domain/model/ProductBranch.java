package com.contatodo.domain.model;

import com.contatodo.shared.constants.ProductConstants;
import com.contatodo.shared.utils.EntityValidation;

/**
 * Quantity of a product assigned to a branch.
 *
 * <p>The branch name is resolved from the branch catalog, never taken from the
 * client request, so the product keeps the authoritative display name.</p>
 *
 * @param branchOid Branch identifier.
 * @param branchName Branch display name resolved from the catalog.
 * @param quantity Quantity of the product stored in the branch.
 */
public record ProductBranch(String branchOid, String branchName, Integer quantity) {

    /**
     * Validates the branch assignment invariants.
     */
    public ProductBranch {
        EntityValidation.requireNotBlank(branchOid, ProductConstants.PRODUCT_BRANCH_INVALID);
        EntityValidation.requireNonNegative(quantity, ProductConstants.PRODUCT_BRANCH_QUANTITY_INVALID);
    }
}
