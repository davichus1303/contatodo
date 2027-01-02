package com.contatodo.application.dto.request;

import java.util.List;

/**
 * Request DTO for creating a sale.
 */
public class CreateSaleRequest {

    private List<CreateSaleProductRequest> products;
    private List<CreateSalePaymentMethodRequest> paymentMethods;
    private String notes;
    private String companyOid;
    private String branchOid;

    /**
     * Gets the product lines included in the sale.
     *
     * @return Product lines.
     */
    public List<CreateSaleProductRequest> getProducts() {
        return products;
    }

    /**
     * Sets the product lines included in the sale.
     *
     * @param products Product lines.
     */
    public void setProducts(List<CreateSaleProductRequest> products) {
        this.products = products;
    }

    /**
     * Gets the optional payment methods assigned to the sale.
     *
     * @return Payment method lines.
     */
    public List<CreateSalePaymentMethodRequest> getPaymentMethods() {
        return paymentMethods;
    }

    /**
     * Sets the optional payment methods assigned to the sale.
     *
     * @param paymentMethods Payment method lines.
     */
    public void setPaymentMethods(List<CreateSalePaymentMethodRequest> paymentMethods) {
        this.paymentMethods = paymentMethods;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    /**
     * Gets the company the record is being created for.
     *
     * <p>Optional. When omitted, the company is taken from the session token. When the
     * token carries no company, this value is used instead, and is left null when neither
     * is available.</p>
     *
     * @return Requested company identifier, or null.
     */
    public String getCompanyOid() {
        return companyOid;
    }

    /**
     * Sets the company the record is being created for.
     *
     * @param companyOid Requested company identifier.
     */
    public void setCompanyOid(String companyOid) {
        this.companyOid = companyOid;
    }

    /**
     * Gets the branch the sale is being recorded for.
     *
     * <p>Optional. When present, the sold quantity is also subtracted from the
     * quantity of every sold product in that branch, in addition to the
     * aggregate stock.</p>
     *
     * @return Branch identifier, or null.
     */
    public String getBranchOid() {
        return branchOid;
    }

    /**
     * Sets the branch the sale is being recorded for.
     *
     * @param branchOid Branch identifier.
     */
    public void setBranchOid(String branchOid) {
        this.branchOid = branchOid;
    }
}
