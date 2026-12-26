package com.contatodo.application.dto.response;

import com.contatodo.application.dto.response.RolePermissionResponse;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Response DTO for a role.
 */
public class RoleResponse {

    private String id;
    private String name;
    private List<RolePermissionResponse> permissions;
    private Boolean isDeleted;
    private Boolean isActive;
    private LocalDateTime createdDate;
    private LocalDateTime updatedDate;
    private String byUserOid;
    private String updatedByUserOid;
    private String companyOid;

    /**
     * Creates an empty role response.
     */
    public RoleResponse() {
    }

    /**
     * Creates a role response with specified values.
     *
     * @param id Role identifier.
     * @param name Role name.
     * @param permissions List of role permissions.
     * @param isDeleted Deletion status.
     * @param isActive Active status.
     * @param createdDate Creation date.
     * @param updatedDate Last update date.
     * @param byUserOid User who created the role.
     */
    public RoleResponse(String id, String name, List<RolePermissionResponse> permissions, Boolean isDeleted, Boolean isActive,
                        LocalDateTime createdDate, LocalDateTime updatedDate, String byUserOid) {
        this.id = id;
        this.name = name;
        this.permissions = permissions;
        this.isDeleted = isDeleted;
        this.isActive = isActive;
        this.createdDate = createdDate;
        this.updatedDate = updatedDate;
        this.byUserOid = byUserOid;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<RolePermissionResponse> getPermissions() {
        return permissions;
    }

    public void setPermissions(List<RolePermissionResponse> permissions) {
        this.permissions = permissions;
    }

    public Boolean getIsDeleted() {
        return isDeleted;
    }

    public void setIsDeleted(Boolean isDeleted) {
        this.isDeleted = isDeleted;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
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

    public String getByUserOid() {
        return byUserOid;
    }

    public void setByUserOid(String byUserOid) {
        this.byUserOid = byUserOid;
    }

    public String getUpdatedByUserOid() {
        return updatedByUserOid;
    }

    public void setUpdatedByUserOid(String updatedByUserOid) {
        this.updatedByUserOid = updatedByUserOid;
    }

    public String getCompanyOid() {
        return companyOid;
    }

    public void setCompanyOid(String companyOid) {
        this.companyOid = companyOid;
    }
}
