package com.contatodo.application.dto.request;

import java.util.List;

/**
 * Request DTO for creating a sale.
 */
public class CreateSaleRequest {

    private List<CreateSaleProductRequest> products;
    private String notes;
    private String companyOid;

    public List<CreateSaleProductRequest> getProducts() {
        return products;
    }

    public void setProducts(List<CreateSaleProductRequest> products) {
        this.products = products;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getCompanyOid() {
        return companyOid;
    }

    public void setCompanyOid(String companyOid) {
        this.companyOid = companyOid;
    }
}
