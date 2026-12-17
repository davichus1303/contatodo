package com.contatodo.application.dto.request;

import com.contatodo.application.dto.response.BranchReferenceResponse;

/**
 * Request DTO for updating a user.
 */
public class UpdateUserRequest {

    private String userName;
    private String email;
    private String password;
    private String name;
    private String phoneNumber;
    private String roleId;
    private Boolean isActive;
    private String companyOid;
    private BranchReferenceResponse branch;

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getRoleId() {
        return roleId;
    }

    public void setRoleId(String roleId) {
        this.roleId = roleId;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }

    public String getCompanyOid() {
        return companyOid;
    }

    public void setCompanyOid(String companyOid) {
        this.companyOid = companyOid;
    }

    public BranchReferenceResponse getBranch() {
        return branch;
    }

    public void setBranch(BranchReferenceResponse branch) {
        this.branch = branch;
    }
}