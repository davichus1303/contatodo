package com.contatodo.application.dto.response;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Response DTO for a product transfer between branches.
 */
public class ProductTransferResponse {

    private String id;
    private List<ProductTransferItemResponse> products;
    private String byUserOid;
    private String companyOid;
    private LocalDateTime createdDate;
    private LocalDateTime updatedDate;
    private Boolean isDeleted;

    public ProductTransferResponse() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public List<ProductTransferItemResponse> getProducts() {
        return products;
    }

    public void setProducts(List<ProductTransferItemResponse> products) {
        this.products = products;
    }

    public String getByUserOid() {
        return byUserOid;
    }

    public void setByUserOid(String byUserOid) {
        this.byUserOid = byUserOid;
    }

    public String getCompanyOid() {
        return companyOid;
    }

    public void setCompanyOid(String companyOid) {
        this.companyOid = companyOid;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }

    public LocalDateTime getUpdatedDate() {
        return updatedDate;
    }

    public void setUpdatedDate(LocalDateTime updatedDate) {
        this.updatedDate = updatedDate;
    }

    public Boolean getIsDeleted() {
        return isDeleted;
    }

    public void setIsDeleted(Boolean isDeleted) {
        this.isDeleted = isDeleted;
    }
}
