package com.contatodo.application.dto.request;

/**
 * Request DTO for creating a branch.
 */
public class CreateBranchRequest {

    private String name;
    private String ubication;
    private String phoneNumber;
    private String companyOid;
    private Boolean transferProducts;

    public CreateBranchRequest() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getUbication() {
        return ubication;
    }

    public void setUbication(String ubication) {
        this.ubication = ubication;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getCompanyOid() {
        return companyOid;
    }

    public void setCompanyOid(String companyOid) {
        this.companyOid = companyOid;
    }

    public Boolean getTransferProducts() {
        return transferProducts;
    }

    public void setTransferProducts(Boolean transferProducts) {
        this.transferProducts = transferProducts;
    }
}
