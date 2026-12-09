package com.contatodo.adapters.outbound.persistence.document;

/**
 * MongoDB embedded document for the quantity of a product stored in a branch.
 */
public class ProductBranchDocument {

    private String branchOid;
    private String branchName;
    private Integer quantity;

    public String getBranchOid() {
        return branchOid;
    }

    public void setBranchOid(String branchOid) {
        this.branchOid = branchOid;
    }

    public String getBranchName() {
        return branchName;
    }

    public void setBranchName(String branchName) {
        this.branchName = branchName;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }
}
