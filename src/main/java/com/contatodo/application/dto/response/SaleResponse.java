package com.contatodo.application.dto.response;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Response DTO for a sale.
 */
public class SaleResponse {

    private String id;
    private Long saleNumber;
    private List<SaleProductResponse> products;
    private List<SalePaymentMethodResponse> paymentMethods;
    private String userOid;
    private String byUserOid;
    private String branchOid;
    private Double totalCost;
    private Double originalTotalPrice;
    private Double totalSalePrice;
    private LocalDateTime saleDate;
    private String notes;
    private LocalDateTime createdDate;
    private LocalDateTime updatedDate;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public Long getSaleNumber() {
        return saleNumber;
    }

    public void setSaleNumber(Long saleNumber) {
        this.saleNumber = saleNumber;
    }

    public List<SaleProductResponse> getProducts() {
        return products;
    }

    public void setProducts(List<SaleProductResponse> products) {
        this.products = products;
    }

    /**
     * Gets the payment methods assigned to the sale.
     *
     * @return Payment method lines, or null when not provided.
     */
    public List<SalePaymentMethodResponse> getPaymentMethods() {
        return paymentMethods;
    }

    /**
     * Sets the payment methods assigned to the sale.
     *
     * @param paymentMethods Payment method lines.
     */
    public void setPaymentMethods(List<SalePaymentMethodResponse> paymentMethods) {
        this.paymentMethods = paymentMethods;
    }

    public String getUserOid() {
        return userOid;
    }

    public void setUserOid(String userOid) {
        this.userOid = userOid;
    }

    public String getByUserOid() {
        return byUserOid;
    }

    public void setByUserOid(String byUserOid) {
        this.byUserOid = byUserOid;
    }

    public String getBranchOid() {
        return branchOid;
    }

    public void setBranchOid(String branchOid) {
        this.branchOid = branchOid;
    }

    public Double getTotalCost() {
        return totalCost;
    }

    public void setTotalCost(Double totalCost) {
        this.totalCost = totalCost;
    }

    public Double getOriginalTotalPrice() {
        return originalTotalPrice;
    }

    public void setOriginalTotalPrice(Double originalTotalPrice) {
        this.originalTotalPrice = originalTotalPrice;
    }

    public Double getTotalSalePrice() {
        return totalSalePrice;
    }

    public void setTotalSalePrice(Double totalSalePrice) {
        this.totalSalePrice = totalSalePrice;
    }

    public LocalDateTime getSaleDate() {
        return saleDate;
    }

    public void setSaleDate(LocalDateTime saleDate) {
        this.saleDate = saleDate;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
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
}
