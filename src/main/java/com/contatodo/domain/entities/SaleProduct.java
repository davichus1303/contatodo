package com.contatodo.domain.entities;

import com.contatodo.domain.model.Money;
import com.contatodo.shared.constants.SaleConstants;
import com.contatodo.shared.utils.EntityValidation;

import java.util.Objects;

/**
 * Immutable product line belonging to a sale.
 *
 * <p>Each line keeps the quantity sold in base units, the unit of measure
 * selected by the customer, the name snapshot of the product and the costs
 * used to calculate the sale totals at the moment of the transaction.</p>
 */
public final class SaleProduct {

    private final String productOid;
    private final String productName;
    private final Integer quantity;
    private final String unitOfMeasureOid;
    private final Double partialPrice;
    private final Money unitRealCost;
    private final Money unitPublicCost;

    /**
     * Creates a sale product line from its builder.
     *
     * @param builder Source builder with all values set.
     */
    private SaleProduct(Builder builder) {
        this.productOid = builder.productOid;
        this.productName = builder.productName;
        this.quantity = builder.quantity;
        this.unitOfMeasureOid = builder.unitOfMeasureOid;
        this.partialPrice = builder.partialPrice;
        this.unitRealCost = builder.unitRealCost;
        this.unitPublicCost = builder.unitPublicCost;
    }

    /**
     * Creates a new empty builder.
     *
     * @return Sale product builder.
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
     * Gets the product name snapshot taken when the sale was registered.
     *
     * @return Product name at the time of the sale.
     */
    public String getProductName() {
        return productName;
    }

    /**
     * Gets the sold quantity in base units.
     *
     * @return Sold quantity.
     */
    public Integer getQuantity() {
        return quantity;
    }

    /**
     * Gets the unit of measure selected by the customer.
     *
     * @return Unit of measure identifier.
     */
    public String getUnitOfMeasureOid() {
        return unitOfMeasureOid;
    }

    /**
     * Gets the agreed price for this product line.
     *
     * @return Partial sale price.
     */
    public Double getPartialPrice() {
        return partialPrice;
    }

    /**
     * Gets the real unit cost used when the sale was registered.
     *
     * @return Real unit cost, or null for legacy lines without cost details.
     */
    public Money getUnitRealCost() {
        return unitRealCost;
    }

    /**
     * Gets the public unit price used when the sale was registered.
     *
     * @return Public unit price, or null for legacy lines without cost details.
     */
    public Money getUnitPublicCost() {
        return unitPublicCost;
    }

    /**
     * Calculates the real cost of this line.
     *
     * @return Quantity multiplied by the real unit cost, or zero when unknown.
     */
    public Money totalCost() {
        return unitRealCost != null ? unitRealCost.multiply(quantity) : Money.zero();
    }

    /**
     * Calculates the list-price total of this line.
     *
     * @return Quantity multiplied by the public unit price, or zero when unknown.
     */
    public Money originalTotalPrice() {
        return unitPublicCost != null ? unitPublicCost.multiply(quantity) : Money.zero();
    }

    /**
     * Converts the partial sale price to money.
     *
     * @return Partial price as money, or zero when absent.
     */
    public Money salePrice() {
        return Money.of(Objects.requireNonNullElse(partialPrice, 0.0));
    }

    /**
     * Fluent builder for {@link SaleProduct} with structural validation.
     */
    public static class Builder {

        private String productOid;
        private String productName;
        private Integer quantity;
        private String unitOfMeasureOid;
        private Double partialPrice;
        private Money unitRealCost;
        private Money unitPublicCost;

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
         * Sets the sold quantity in base units.
         *
         * @param quantity Sold quantity.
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
         * Sets the agreed price for this product line.
         *
         * @param partialPrice Partial sale price.
         * @return This builder.
         */
        public Builder partialPrice(Double partialPrice) {
            this.partialPrice = partialPrice;
            return this;
        }

        /**
         * Sets the real unit cost.
         *
         * @param unitRealCost Real unit cost.
         * @return This builder.
         */
        public Builder unitRealCost(Money unitRealCost) {
            this.unitRealCost = unitRealCost;
            return this;
        }

        /**
         * Sets the public unit price.
         *
         * @param unitPublicCost Public unit price.
         * @return This builder.
         */
        public Builder unitPublicCost(Money unitPublicCost) {
            this.unitPublicCost = unitPublicCost;
            return this;
        }

        /**
         * Builds the sale product line validating its structural invariants.
         *
         * @return Immutable sale product line.
         * @throws com.contatodo.domain.exception.InvalidEntityStateException when mandatory fields are missing.
         */
        public SaleProduct build() {
            EntityValidation.requireNotBlank(productOid, SaleConstants.SALE_PRODUCT_OID_REQUIRED);
            EntityValidation.requirePositive(quantity, SaleConstants.SALE_QUANTITY_REQUIRED);
            EntityValidation.requireNonNegative(partialPrice, SaleConstants.SALE_PARTIAL_PRICE_REQUIRED);
            return new SaleProduct(this);
        }
    }
}
