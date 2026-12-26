package com.contatodo.domain.entities;

import com.contatodo.domain.model.Defaultable;
import com.contatodo.shared.constants.ValidationConstants;
import com.contatodo.shared.utils.EntityValidation;

import java.time.LocalDateTime;

/**
 * Domain entity representing a payment method of a company.
 *
 * <p>Instances are immutable; logical deletion is expressed through the
 * {@link #markDeleted()} transition which returns a new instance.
 * Construction is only possible through {@link Builder#build()}.</p>
 */
public final class PaymentMethod implements Defaultable<PaymentMethod> {

    private final String id;
    private final String name;
    private final String description;
    private final String companyOid;
    private final LocalDateTime createdDate;
    private final LocalDateTime updatedDate;
    private final String byUserOid;
    private final Boolean isDelete;
    private final Boolean isActive;
    private final Boolean isDefault;

    /**
     * Creates a payment method from its builder.
     *
     * @param builder Source builder with all values set.
     */
    private PaymentMethod(Builder builder) {
        this.id = builder.id;
        this.name = builder.name;
        this.description = builder.description;
        this.companyOid = builder.companyOid;
        this.createdDate = builder.createdDate;
        this.updatedDate = builder.updatedDate;
        this.byUserOid = builder.byUserOid;
        this.isDelete = builder.isDelete;
        this.isActive = builder.isActive;
        this.isDefault = builder.isDefault;
    }

    /**
     * Creates a new empty builder.
     *
     * @return Payment method builder.
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Performs the logical deletion of the payment method.
     *
     * <p>A deleted payment method can no longer be the company default, so the
     * default flag is cleared. No other method is promoted automatically.</p>
     *
     * @return New instance flagged as deleted, inactive and non-default with a refreshed update date.
     */
    public PaymentMethod markDeleted() {
        return copyBase()
                .isActive(false)
                .isDelete(true)
                .isDefault(false)
                .updatedDate(LocalDateTime.now())
                .build();
    }

    /**
     * Resolves whether this payment method is the company default.
     *
     * @return True when the default flag is set.
     */
    @Override
    public boolean isDefault() {
        return Boolean.TRUE.equals(this.isDefault);
    }

    /**
     * Clears the default flag when it is set.
     *
     * @return A new non-default instance when this method was default, otherwise this same instance.
     */
    @Override
    public PaymentMethod clearDefault() {
        if (!Boolean.TRUE.equals(this.isDefault)) {
            return this;
        }
        return copyBase()
                .isDefault(false)
                .updatedDate(LocalDateTime.now())
                .build();
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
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

    public Boolean getIsDefault() {
        return isDefault;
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
                .description(description)
                .companyOid(companyOid)
                .createdDate(createdDate)
                .updatedDate(updatedDate)
                .byUserOid(byUserOid)
                .isDelete(isDelete)
                .isActive(isActive)
                .isDefault(isDefault);
    }

    /**
     * Fluent builder for {@link PaymentMethod} with invariant validation.
     */
    public static class Builder {

        private String id;
        private String name;
        private String description;
        private String companyOid;
        private LocalDateTime createdDate;
        private LocalDateTime updatedDate;
        private String byUserOid;
        private Boolean isDelete;
        private Boolean isActive;
        private Boolean isDefault;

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
         * Sets the description.
         *
         * @param description Description.
         * @return This builder.
         */
        public Builder description(String description) {
            this.description = description;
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
         * Sets the default flag.
         *
         * @param isDefault Default flag.
         * @return This builder.
         */
        public Builder isDefault(Boolean isDefault) {
            this.isDefault = isDefault;
            return this;
        }

        /**
         * Builds the payment method validating its invariants.
         *
         * <p>The default flag is normalized to {@code false} when absent so the
         * entity never carries a null default state.</p>
         *
         * @return Immutable payment method.
         * @throws com.contatodo.domain.exception.InvalidEntityStateException if the name is missing.
         */
        public PaymentMethod build() {
            EntityValidation.requireNotBlank(name, ValidationConstants.FIELD_REQUIRED);
            if (isDefault == null) {
                isDefault = false;
            }
            return new PaymentMethod(this);
        }
    }
}
