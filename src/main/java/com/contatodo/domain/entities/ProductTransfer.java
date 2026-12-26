package com.contatodo.domain.entities;

import com.contatodo.domain.model.CompanyOid;
import com.contatodo.shared.constants.ProductTransferConstants;
import com.contatodo.shared.utils.EntityValidation;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Domain entity representing a transfer of product stock between branches.
 *
 * <p>Instances are immutable. A transfer groups one or more product lines and
 * can only be created through {@link #register(List, String, CompanyOid)},
 * which enforces the business rule that every transfer must carry at least
 * one line. Hydration from persistence uses {@link Builder#build()}, which
 * only checks structural integrity so stored data can still be read.</p>
 */
public final class ProductTransfer {

    private final String id;
    private final List<ProductTransferItem> products;
    private final String byUserOid;
    private final CompanyOid companyOid;
    private final LocalDateTime createdDate;
    private final LocalDateTime updatedDate;
    private final Boolean isDeleted;

    /**
     * Creates a product transfer from its builder.
     *
     * @param builder Source builder with all values set.
     */
    private ProductTransfer(Builder builder) {
        this.id = builder.id;
        this.products = builder.products == null ? List.of() : List.copyOf(builder.products);
        this.byUserOid = builder.byUserOid;
        this.companyOid = builder.companyOid;
        this.createdDate = builder.createdDate;
        this.updatedDate = builder.updatedDate;
        this.isDeleted = builder.isDeleted;
    }

    /**
     * Creates a new empty builder.
     *
     * @return Product transfer builder.
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Registers a new transfer enforcing its invariants.
     *
     * @param products Product lines moved between branches.
     * @param byUserOid User registering the transfer.
     * @param companyOid Owning company identifier (null for root).
     * @return Immutable transfer ready to persist.
     * @throws com.contatodo.domain.exception.InvalidEntityStateException if mandatory fields are missing.
     */
    public static ProductTransfer register(
            List<ProductTransferItem> products,
            String byUserOid,
            CompanyOid companyOid
    ) {
        Objects.requireNonNull(products, ProductTransferConstants.TRANSFER_PRODUCTS_NOT_NULL);
        LocalDateTime now = LocalDateTime.now();
        return builder()
                .products(products)
                .byUserOid(byUserOid)
                .companyOid(companyOid)
                .createdDate(now)
                .updatedDate(now)
                .isDeleted(false)
                .build();
    }

    /**
     * Gets the identifier.
     *
     * @return Transfer identifier.
     */
    public String getId() {
        return id;
    }

    /**
     * Gets the product lines moved by the transfer.
     *
     * @return Unmodifiable list of product lines.
     */
    public List<ProductTransferItem> getProducts() {
        return products;
    }

    /**
     * Gets the identifier of the user who registered the transfer.
     *
     * @return Creator user identifier.
     */
    public String getByUserOid() {
        return byUserOid;
    }

    /**
     * Gets the owning company identifier.
     *
     * @return Company identifier.
     */
    public CompanyOid getCompanyOid() {
        return companyOid;
    }

    /**
     * Gets the creation date.
     *
     * @return Creation date.
     */
    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    /**
     * Gets the last update date.
     *
     * @return Last update date.
     */
    public LocalDateTime getUpdatedDate() {
        return updatedDate;
    }

    /**
     * Gets the logical delete flag.
     *
     * @return True when the transfer was deleted.
     */
    public Boolean getIsDeleted() {
        return isDeleted;
    }

    /**
     * Performs the logical deletion of the transfer.
     *
     * @return New instance flagged as deleted with a refreshed update date.
     */
    public ProductTransfer markDeleted() {
        return copyBase()
                .isDeleted(true)
                .updatedDate(LocalDateTime.now())
                .build();
    }

    /**
     * Replaces the product lines of the transfer.
     *
     * <p>The creator, the creation date and the company are never changed;
     * every replacement refreshes the update date.</p>
     *
     * @param newProducts Product lines to persist.
     * @return New immutable transfer instance with the replaced lines.
     */
    public ProductTransfer withProducts(List<ProductTransferItem> newProducts) {
        return copyBase()
                .products(newProducts)
                .updatedDate(LocalDateTime.now())
                .build();
    }

    /**
     * Creates a builder preloaded with the current state.
     *
     * @return Preloaded builder.
     */
    private Builder copyBase() {
        return builder()
                .id(id)
                .products(products)
                .byUserOid(byUserOid)
                .companyOid(companyOid)
                .createdDate(createdDate)
                .updatedDate(updatedDate)
                .isDeleted(isDeleted);
    }

    /**
     * Fluent builder for {@link ProductTransfer} with structural validation.
     */
    public static class Builder {

        private String id;
        private List<ProductTransferItem> products;
        private String byUserOid;
        private CompanyOid companyOid;
        private LocalDateTime createdDate;
        private LocalDateTime updatedDate;
        private Boolean isDeleted;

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
         * Sets the product lines moved by the transfer.
         *
         * @param products Product lines.
         * @return This builder.
         */
        public Builder products(List<ProductTransferItem> products) {
            this.products = products;
            return this;
        }

        /**
         * Sets the creator user identifier.
         *
         * @param byUserOid Creator identifier.
         * @return This builder.
         */
        public Builder byUserOid(String byUserOid) {
            this.byUserOid = byUserOid;
            return this;
        }

        /**
         * Sets the owning company identifier.
         *
         * @param companyOid Company identifier.
         * @return This builder.
         */
        public Builder companyOid(CompanyOid companyOid) {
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
         * Sets the logical delete flag.
         *
         * @param isDeleted Delete flag.
         * @return This builder.
         */
        public Builder isDeleted(Boolean isDeleted) {
            this.isDeleted = isDeleted;
            return this;
        }

        /**
         * Builds the transfer validating its structural invariants.
         *
         * @return Immutable product transfer.
         * @throws com.contatodo.domain.exception.InvalidEntityStateException if mandatory fields are missing.
         */
        public ProductTransfer build() {
            if (products == null || products.isEmpty()) {
                throw new com.contatodo.domain.exception.InvalidEntityStateException(
                        ProductTransferConstants.TRANSFER_PRODUCTS_REQUIRED
                );
            }
            EntityValidation.requireNotBlank(byUserOid, ProductTransferConstants.TRANSFER_USER_REQUIRED);
            return new ProductTransfer(this);
        }
    }
}
