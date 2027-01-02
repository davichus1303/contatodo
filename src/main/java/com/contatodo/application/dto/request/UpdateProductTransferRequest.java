package com.contatodo.application.dto.request;

import java.util.List;

/**
 * Request DTO for replacing the product lines of a transfer.
 *
 * <p>The supplied list replaces the stored lines completely: lines that no
 * longer match are reverted from the branch stock and new or changed lines
 * are applied. The creator, creation date and company are never changed.</p>
 */
public class UpdateProductTransferRequest {

    private List<ProductTransferItemRequest> products;

    public UpdateProductTransferRequest() {
    }

    public List<ProductTransferItemRequest> getProducts() {
        return products;
    }

    public void setProducts(List<ProductTransferItemRequest> products) {
        this.products = products;
    }
}
