package com.contatodo.domain.entities;

import com.contatodo.shared.constants.ProductTransferConstants;
import com.contatodo.shared.utils.EntityValidation;

/**
 * Immutable product line belonging to a transfer between branches.
 *
 * <p>Each line keeps the quantity moved in base units, the unit of measure
 * selected by the user and the name snapshots of the product and both
 * branches taken when the transfer was registered, so the record stays
 * readable even if the catalog entries are renamed later.</p>
 */
public final class ProductTransferItem {

    private final String productOid;
    private final String productName;
    private final Integer quantity;
    private final String unitOfMeasureOid;
    private final String unitName;
    private final String originBranchOid;
    private final String originBranchName;
    private final String destinationBranchOid;
    private final String destinationBranchName;

    /**
     * Creates a transfer product line from its builder.
     *
     * @param builder Source builder with all values set.
     */
    private ProductTransferItem(Builder builder) {
        this.productOid = builder.productOid;
        this.productName = builder.productName;
        this.quantity = builder.quantity;
        this.unitOfMeasureOid = builder.unitOfMeasureOid;
        this.unitName = builder.unitName;
        this.originBranchOid = builder.originBranchOid;
        this.originBranchName = builder.originBranchName;
        this.destinationBranchOid = builder.destinationBranchOid;
        this.destinationBranchName = builder.destinationBranchName;
    }

    /**
     * Creates a new empty builder.
     *
     * @return Transfer item builder.
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Gets the product identifier.
     *
     * @return Product identifier.
     */
    public String getProductOid() {
        return productOid;
    }

    /**
     * Gets the product name snapshot taken when the transfer was registered.
     *
     * @return Product name at the time of the transfer.
     */
    public String getProductName() {
        return productName;
    }

    /**
     * Gets the transferred quantity in base units.
     *
     * @return Transferred quantity.
     */
    public Integer getQuantity() {
        return quantity;
    }

    /**
     * Gets the unit of measure selected by the user.
     *
     * @return Unit of measure identifier.
     */
    public String getUnitOfMeasureOid() {
        return unitOfMeasureOid;
    }

    /**
     * Gets the unit of measure name snapshot.
     *
     * @return Unit of measure name at the time of the transfer.
     */
    public String getUnitName() {
        return unitName;
    }

    /**
     * Gets the branch the stock is taken from.
     *
     * @return Origin branch identifier.
     */
    public String getOriginBranchOid() {
        return originBranchOid;
    }

    /**
     * Gets the origin branch name snapshot.
     *
     * @return Origin branch name at the time of the transfer.
     */
    public String getOriginBranchName() {
        return originBranchName;
    }

    /**
     * Gets the branch the stock is moved to.
     *
     * @return Destination branch identifier.
     */
    public String getDestinationBranchOid() {
        return destinationBranchOid;
    }

    /**
     * Gets the destination branch name snapshot.
     *
     * @return Destination branch name at the time of the transfer.
     */
    public String getDestinationBranchName() {
        return destinationBranchName;
    }

    /**
     * Fluent builder for {@link ProductTransferItem} with structural validation.
     */
    public static class Builder {

        private String productOid;
        private String productName;
        private Integer quantity;
        private String unitOfMeasureOid;
        private String unitName;
        private String originBranchOid;
        private String originBranchName;
        private String destinationBranchOid;
        private String destinationBranchName;

        /**
         * Sets the product identifier.
         *
         * @param productOid Product identifier.
         * @return This builder.
         */
        public Builder productOid(String productOid) {
            this.productOid = productOid;
            return this;
        }

        /**
         * Sets the product name snapshot.
         *
         * @param productName Product name.
         * @return This builder.
         */
        public Builder productName(String productName) {
            this.productName = productName;
            return this;
        }

        /**
         * Sets the transferred quantity in base units.
         *
         * @param quantity Transferred quantity.
         * @return This builder.
         */
        public Builder quantity(Integer quantity) {
            this.quantity = quantity;
            return this;
        }

        /**
         * Sets the selected unit of measure.
         *
         * @param unitOfMeasureOid Unit of measure identifier.
         * @return This builder.
         */
        public Builder unitOfMeasureOid(String unitOfMeasureOid) {
            this.unitOfMeasureOid = unitOfMeasureOid;
            return this;
        }

        /**
         * Sets the unit of measure name snapshot.
         *
         * @param unitName Unit of measure name.
         * @return This builder.
         */
        public Builder unitName(String unitName) {
            this.unitName = unitName;
            return this;
        }

        /**
         * Sets the origin branch identifier.
         *
         * @param originBranchOid Origin branch identifier.
         * @return This builder.
         */
        public Builder originBranchOid(String originBranchOid) {
            this.originBranchOid = originBranchOid;
            return this;
        }

        /**
         * Sets the origin branch name snapshot.
         *
         * @param originBranchName Origin branch name.
         * @return This builder.
         */
        public Builder originBranchName(String originBranchName) {
            this.originBranchName = originBranchName;
            return this;
        }

        /**
         * Sets the destination branch identifier.
         *
         * @param destinationBranchOid Destination branch identifier.
         * @return This builder.
         */
        public Builder destinationBranchOid(String destinationBranchOid) {
            this.destinationBranchOid = destinationBranchOid;
            return this;
        }

        /**
         * Sets the destination branch name snapshot.
         *
         * @param destinationBranchName Destination branch name.
         * @return This builder.
         */
        public Builder destinationBranchName(String destinationBranchName) {
            this.destinationBranchName = destinationBranchName;
            return this;
        }

        /**
         * Builds the transfer product line validating its structural invariants.
         *
         * @return Immutable transfer product line.
         * @throws com.contatodo.domain.exception.InvalidEntityStateException when mandatory fields are missing or the route is invalid.
         */
        public ProductTransferItem build() {
            EntityValidation.requireNotBlank(productOid, ProductTransferConstants.TRANSFER_PRODUCT_OID_REQUIRED);
            EntityValidation.requirePositive(quantity, ProductTransferConstants.TRANSFER_QUANTITY_REQUIRED);
            EntityValidation.requireNotBlank(
                    unitOfMeasureOid, ProductTransferConstants.TRANSFER_UNIT_OF_MEASURE_REQUIRED);
            EntityValidation.requireNotBlank(
                    originBranchOid, ProductTransferConstants.TRANSFER_ORIGIN_BRANCH_REQUIRED);
            EntityValidation.requireNotBlank(
                    destinationBranchOid, ProductTransferConstants.TRANSFER_DESTINATION_BRANCH_REQUIRED);
            if (originBranchOid.equals(destinationBranchOid)) {
                throw new com.contatodo.domain.exception.InvalidEntityStateException(
                        ProductTransferConstants.TRANSFER_SAME_BRANCH);
            }
            return new ProductTransferItem(this);
        }
    }
}
