package com.contatodo.application.dto.request;

/**
 * Request DTO for updating a payment method.
 *
 * <p>Only the fields present in the request are applied; a null field keeps
 * the current persisted value.</p>
 */
public class UpdatePaymentMethodRequest {

    private String name;
    private String description;
    private String companyOid;
    private Boolean isActive;
    private Boolean isDefault;

    public UpdatePaymentMethodRequest() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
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

    public Boolean getIsDefault() {
        return isDefault;
    }

    public void setIsDefault(Boolean isDefault) {
        this.isDefault = isDefault;
    }
}
