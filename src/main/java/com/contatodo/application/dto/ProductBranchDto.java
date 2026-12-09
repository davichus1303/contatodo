package com.contatodo.application.dto;

/**
 * DTO for the quantity of a product stored in a branch.
 *
 * <p>Used both in create/update requests and in product responses. On writes
 * the client only needs to send the branch identifier and the quantity: the
 * branch name is resolved from the branch catalog.</p>
 */
public class ProductBranchDto {

    private String branchOid;
    private String branchName;
    private Integer quantity;

    public ProductBranchDto() {
    }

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
