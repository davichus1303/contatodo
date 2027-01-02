package com.contatodo.application.dto.request;

import java.util.List;

/**
 * Request DTO for creating a product transfer between branches.
 */
public class CreateProductTransferRequest {

    private String companyOid;
    private List<ProductTransferItemRequest> products;

    public CreateProductTransferRequest() {
    }

    public String getCompanyOid() {
        return companyOid;
    }

    public void setCompanyOid(String companyOid) {
        this.companyOid = companyOid;
    }

    public List<ProductTransferItemRequest> getProducts() {
        return products;
    }

    public void setProducts(List<ProductTransferItemRequest> products) {
        this.products = products;
    }
}
