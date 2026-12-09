package com.contatodo.application.dto.request;

/**
 * Request DTO for updating a branch.
 *
 * <p>Only the fields present in the request are applied; a null field keeps
 * the current persisted value.</p>
 */
public class UpdateBranchRequest {

    private String name;
    private String ubication;
    private String phoneNumber;
    private String companyOid;
    private Boolean isActive;

    public UpdateBranchRequest() {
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

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }
}
