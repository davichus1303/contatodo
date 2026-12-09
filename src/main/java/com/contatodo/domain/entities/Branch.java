package com.contatodo.domain.entities;

import com.contatodo.shared.constants.ValidationConstants;
import com.contatodo.shared.utils.EntityValidation;

import java.time.LocalDateTime;

/**
 * Domain entity representing a branch of a company.
 *
 * <p>Instances are immutable; logical deletion is expressed through the
 * {@link #markDeleted()} transition which returns a new instance.
 * Construction is only possible through {@link Builder#build()}.</p>
 */
public final class Branch {

    private final String id;
    private final String name;
    private final String ubication;
    private final String phoneNumber;
    private final String companyOid;
    private final LocalDateTime createdDate;
    private final LocalDateTime updatedDate;
    private final String byUserOid;
    private final Boolean isDelete;
    private final Boolean isActive;

    /**
     * Creates a branch from its builder.
     *
     * @param builder Source builder with all values set.
     */
    private Branch(Builder builder) {
        this.id = builder.id;
        this.name = builder.name;
        this.ubication = builder.ubication;
        this.phoneNumber = builder.phoneNumber;
        this.companyOid = builder.companyOid;
        this.createdDate = builder.createdDate;
        this.updatedDate = builder.updatedDate;
        this.byUserOid = builder.byUserOid;
        this.isDelete = builder.isDelete;
        this.isActive = builder.isActive;
    }

    /**
     * Creates a new empty builder.
     *
     * @return Branch builder.
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Performs the logical deletion of the branch.
     *
     * @return New instance flagged as deleted and inactive with a refreshed update date.
     */
    public Branch markDeleted() {
        return copyBase()
                .isActive(false)
                .isDelete(true)
                .updatedDate(LocalDateTime.now())
                .build();
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getUbication() {
        return ubication;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getCompanyOid() {
        return companyOid;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public LocalDateTime getUpdatedDate() {
        return updatedDate;
    }

    public String getByUserOid() {
        return byUserOid;
    }

    public Boolean getIsDelete() {
        return isDelete;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    /**
     * Creates a builder preloaded with the current state.
     *
     * @return Preloaded builder.
     */
    private Builder copyBase() {
        return builder()
                .id(id)
                .name(name)
                .ubication(ubication)
                .phoneNumber(phoneNumber)
                .companyOid(companyOid)
                .createdDate(createdDate)
                .updatedDate(updatedDate)
                .byUserOid(byUserOid)
                .isDelete(isDelete)
                .isActive(isActive);
    }

    /**
     * Fluent builder for {@link Branch} with invariant validation.
     */
    public static class Builder {

        private String id;
        private String name;
        private String ubication;
        private String phoneNumber;
        private String companyOid;
        private LocalDateTime createdDate;
        private LocalDateTime updatedDate;
        private String byUserOid;
        private Boolean isDelete;
        private Boolean isActive;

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
         * Sets the name.
         *
         * @param name Name.
         * @return This builder.
         */
        public Builder name(String name) {
            this.name = name;
            return this;
        }

        /**
         * Sets the location.
         *
         * @param ubication Location.
         * @return This builder.
         */
        public Builder ubication(String ubication) {
            this.ubication = ubication;
            return this;
        }

        /**
         * Sets the phone number.
         *
         * @param phoneNumber Phone number.
         * @return This builder.
         */
        public Builder phoneNumber(String phoneNumber) {
            this.phoneNumber = phoneNumber;
            return this;
        }

        /**
         * Sets the owning company identifier.
         *
         * @param companyOid Company identifier.
         * @return This builder.
         */
        public Builder companyOid(String companyOid) {
            this.companyOid = companyOid;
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
         * Sets the creator identifier.
         *
         * @param byUserOid Creator identifier.
         * @return This builder.
         */
        public Builder byUserOid(String byUserOid) {
            this.byUserOid = byUserOid;
            return this;
        }

        /**
         * Sets the logical delete flag.
         *
         * @param isDelete Delete flag.
         * @return This builder.
         */
        public Builder isDelete(Boolean isDelete) {
            this.isDelete = isDelete;
            return this;
        }

        /**
         * Sets the active flag.
         *
         * @param isActive Active flag.
         * @return This builder.
         */
        public Builder isActive(Boolean isActive) {
            this.isActive = isActive;
            return this;
        }

        /**
         * Builds the branch validating its invariants.
         *
         * @return Immutable branch.
         * @throws com.contatodo.domain.exception.InvalidEntityStateException if the name is missing.
         */
        public Branch build() {
            EntityValidation.requireNotBlank(name, ValidationConstants.FIELD_REQUIRED);
            return new Branch(this);
        }
    }
}
