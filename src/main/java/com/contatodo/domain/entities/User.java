package com.contatodo.domain.entities;

import com.contatodo.domain.exception.InvalidEntityStateException;
import com.contatodo.domain.model.Email;
import com.contatodo.shared.constants.UserConstants;
import com.contatodo.shared.utils.EntityValidation;

import java.time.LocalDateTime;

/**
 * Domain entity representing a user.
 *
 * <p>Instances are immutable; logical deletion is expressed through the
 * {@link #markDeleted()} transition which returns a new instance.
 * Construction is only possible through {@link Builder#build()}, which
 * validates mandatory fields and email format.</p>
 */
public final class User {

    private final String id;
    private final String userName;
    private final String email;
    private final String password;
    private final String name;
    private final String phoneNumber;
    private final String roleId;
    private final String companyOid;
    private final String branchOid;
    private final String byUserOid;
    private final boolean isActive;
    private final boolean isDelete;
    private final LocalDateTime createdDate;
    private final LocalDateTime updatedDate;
    private final String updatedByUserOid;
    private final boolean isFirstLogin;

    /**
     * Creates a user from its builder.
     *
     * @param builder Source builder with all values set.
     */
    private User(Builder builder) {
        this.id = builder.id;
        this.userName = builder.userName;
        this.email = builder.email;
        this.password = builder.password;
        this.name = builder.name;
        this.phoneNumber = builder.phoneNumber;
        this.roleId = builder.roleId;
        this.companyOid = builder.companyOid;
        this.branchOid = builder.branchOid;
        this.byUserOid = builder.byUserOid;
        this.isActive = builder.isActive;
        this.isDelete = builder.isDelete;
        this.createdDate = builder.createdDate;
        this.updatedDate = builder.updatedDate;
        this.updatedByUserOid = builder.updatedByUserOid;
        this.isFirstLogin = builder.isFirstLogin;
    }

    /**
     * Creates a new empty builder.
     *
     * @return User builder.
     */
    public static Builder builder() {
        return new Builder();
    }

    public String getId() {
        return id;
    }

    public String getUserName() {
        return userName;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    public String getName() {
        return name;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getRoleId() {
        return roleId;
    }

    public String getCompanyOid() {
        return companyOid;
    }

    public String getBranchOid() {
        return branchOid;
    }

    public String getByUserOid() {
        return byUserOid;
    }

    public boolean isActive() {
        return isActive;
    }

    public boolean isDelete() {
        return isDelete;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public LocalDateTime getUpdatedDate() {
        return updatedDate;
    }

    public String getUpdatedByUserOid() {
        return updatedByUserOid;
    }

    public boolean isFirstLogin() {
        return isFirstLogin;
    }

    /**
     * Performs the logical deletion of the user.
     *
     * @return New user instance flagged as deleted and inactive.
     */
    public User markDeleted() {
        Builder builder = copyBase();
        builder.isDelete = true;
        builder.isActive = false;
        builder.updatedDate = LocalDateTime.now();
        return new User(builder);
    }

    /**
     * Deactivates the user without flagging it as deleted.
     *
     * @return New user instance flagged as inactive, preserving its deletion state.
     */
    public User deactivate() {
        Builder builder = copyBase();
        builder.isActive = false;
        builder.updatedDate = LocalDateTime.now();
        return new User(builder);
    }

    /**
     * Replaces the stored password with a new hashed value.
     *
     * @param hashedPassword Newly hashed password.
     * @param updatedByUserOid Identifier of the user that performs the change.
     * @return New user instance with the password and audit fields updated.
     */
    public User changePassword(String hashedPassword, String updatedByUserOid) {
        Builder builder = copyBase();
        builder.password = hashedPassword;
        builder.isFirstLogin = false;
        builder.updatedDate = LocalDateTime.now();
        builder.updatedByUserOid = updatedByUserOid;
        return new User(builder);
    }

    /**
     * Creates a builder preloaded with the current state.
     *
     * @return Preloaded builder.
     */
    private Builder copyBase() {
        return builder()
                .id(id)
                .userName(userName)
                .email(email)
                .password(password)
                .name(name)
                .phoneNumber(phoneNumber)
                .roleId(roleId)
                .companyOid(companyOid)
                .branchOid(branchOid)
                .byUserOid(byUserOid)
                .isActive(isActive)
                .isDelete(isDelete)
                .createdDate(createdDate)
                .updatedDate(updatedDate)
                .updatedByUserOid(updatedByUserOid)
                .isFirstLogin(isFirstLogin);
    }

    /**
     * Fluent builder for {@link User} with invariant validation.
     */
    public static class Builder {

        private String id;
        private String userName;
        private String email;
        private String password;
        private String name;
        private String phoneNumber;
        private String roleId;
        private String companyOid;
        private String branchOid;
        private String byUserOid;
        private boolean isActive = true;
        private boolean isDelete;
        private LocalDateTime createdDate;
        private LocalDateTime updatedDate;
        private String updatedByUserOid;
        private boolean isFirstLogin = true;

        /**
         * Sets the identifier.
         *
         * @param id Identifier.
         * @return This builder.
         */
        public Builder id(String id) {
            this.id = id;
            return this;
        }

        /**
         * Sets the username.
         *
         * @param userName Username.
         * @return This builder.
         */
        public Builder userName(String userName) {
            this.userName = userName;
            return this;
        }

        /**
         * Sets and validates the email format.
         *
         * @param email Email text.
         * @return This builder.
         */
        public Builder email(String email) {
            this.email = email;
            return this;
        }

        /**
         * Sets the hashed password.
         *
         * @param password Hashed password.
         * @return This builder.
         */
        public Builder password(String password) {
            this.password = password;
            return this;
        }

        /**
         * Sets the display name.
         *
         * @param name Display name.
         * @return This builder.
         */
        public Builder name(String name) {
            this.name = name;
            return this;
        }

        /**
         * Sets the optional contact phone number.
         *
         * @param phoneNumber Phone number.
         * @return This builder.
         */
        public Builder phoneNumber(String phoneNumber) {
            this.phoneNumber = phoneNumber;
            return this;
        }

        /**
         * Sets the related role identifier.
         *
         * @param roleId Role identifier.
         * @return This builder.
         */
        public Builder roleId(String roleId) {
            this.roleId = roleId;
            return this;
        }

        /**
         * Sets the optional company identifier.
         *
         * @param companyOid Company identifier.
         * @return This builder.
         */
        public Builder companyOid(String companyOid) {
            this.companyOid = companyOid;
            return this;
        }

        /**
         * Sets the optional branch identifier.
         *
         * @param branchOid Branch identifier.
         * @return This builder.
         */
        public Builder branchOid(String branchOid) {
            this.branchOid = branchOid;
            return this;
        }

        /**
         * Sets the identifier of the user that created this user.
         *
         * @param byUserOid Creating user identifier.
         * @return This builder.
         */
        public Builder byUserOid(String byUserOid) {
            this.byUserOid = byUserOid;
            return this;
        }

        /**
         * Sets the active flag.
         *
         * @param isActive Active flag.
         * @return This builder.
         */
        public Builder isActive(boolean isActive) {
            this.isActive = isActive;
            return this;
        }

        /**
         * Sets the logical delete flag.
         *
         * @param isDelete Delete flag.
         * @return This builder.
         */
        public Builder isDelete(boolean isDelete) {
            this.isDelete = isDelete;
            return this;
        }

        /**
         * Sets the creation date.
         *
         * @param createdDate Creation date.
         * @return This builder.
         */
        public Builder createdDate(LocalDateTime createdDate) {
            this.createdDate = createdDate;
            return this;
        }

        /**
         * Sets the last update date.
         *
         * @param updatedDate Update date.
         * @return This builder.
         */
        public Builder updatedDate(LocalDateTime updatedDate) {
            this.updatedDate = updatedDate;
            return this;
        }

        /**
         * Sets the last updater identifier.
         *
         * @param updatedByUserOid Updater identifier.
         * @return This builder.
         */
        public Builder updatedByUserOid(String updatedByUserOid) {
            this.updatedByUserOid = updatedByUserOid;
            return this;
        }

        /**
         * Sets whether the user still needs to complete the first login flow.
         *
         * @param isFirstLogin First login flag.
         * @return This builder.
         */
        public Builder isFirstLogin(boolean isFirstLogin) {
            this.isFirstLogin = isFirstLogin;
            return this;
        }

        /**
         * Builds the user validating its invariants.
         *
         * @return Immutable user.
         * @throws InvalidEntityStateException if mandatory fields are missing or the email format is invalid.
         */
        public User build() {
            EntityValidation.requireNotBlank(userName, UserConstants.USER_USERNAME_REQUIRED);
            EntityValidation.requireNotBlank(email, UserConstants.USER_EMAIL_REQUIRED);
            Email.of(email);
            if (password == null || password.isEmpty()) {
                throw new InvalidEntityStateException(UserConstants.USER_PASSWORD_REQUIRED);
            }
            EntityValidation.requireNotBlank(name, UserConstants.USER_NAME_REQUIRED);
            return new User(this);
        }
    }
}