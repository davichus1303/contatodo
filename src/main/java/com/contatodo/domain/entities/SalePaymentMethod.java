package com.contatodo.domain.entities;

import com.contatodo.domain.exception.InvalidEntityStateException;
import com.contatodo.shared.utils.EntityValidation;

/**
 * Immutable payment method line belonging to a sale.
 *
 * <p>Each line keeps the payment method identifier and name snapshot, plus the
 * amount assigned to that method. The sum of amounts across all lines must
 * equal the total sale price; that invariant is enforced by the application
 * service when registering the sale.</p>
 */
public final class SalePaymentMethod {

    private final String oid;
    private final String name;
    private final Double amount;

    /**
     * Creates a sale payment method line from its builder.
     *
     * @param builder Source builder with all values set.
     */
    private SalePaymentMethod(Builder builder) {
        this.oid = builder.oid;
        this.name = builder.name;
        this.amount = builder.amount;
    }

    /**
     * Creates a new empty builder.
     *
     * @return Sale payment method builder.
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Gets the payment method identifier.
     *
     * @return Payment method identifier.
     */
    public String getOid() {
        return oid;
    }

    /**
     * Gets the payment method name snapshot.
     *
     * @return Payment method name.
     */
    public String getName() {
        return name;
    }

    /**
     * Gets the amount assigned to this payment method.
     *
     * @return Assigned amount.
     */
    public Double getAmount() {
        return amount;
    }

    /**
     * Fluent builder for {@link SalePaymentMethod} with structural validation.
     */
    public static class Builder {

        private String oid;
        private String name;
        private Double amount;

        /**
         * Sets the payment method identifier.
         *
         * @param oid Payment method identifier.
         * @return This builder.
         */
        public Builder oid(String oid) {
            this.oid = oid;
            return this;
        }

        /**
         * Sets the payment method name snapshot.
         *
         * @param name Payment method name.
         * @return This builder.
         */
        public Builder name(String name) {
            this.name = name;
            return this;
        }

        /**
         * Sets the amount assigned to this payment method.
         *
         * @param amount Assigned amount.
         * @return This builder.
         */
        public Builder amount(Double amount) {
            this.amount = amount;
            return this;
        }

        /**
         * Builds the sale payment method line validating its structural invariants.
         *
         * @return Immutable sale payment method line.
         * @throws InvalidEntityStateException when mandatory fields are missing or amount is invalid.
         */
        public SalePaymentMethod build() {
            EntityValidation.requireNotBlank(oid, "Payment method identifier is required.");
            EntityValidation.requireNotBlank(name, "Payment method name is required.");
            EntityValidation.requireNonNegative(amount, "Payment method amount must not be negative.");
            if (amount == null || !Double.isFinite(amount)) {
                throw new InvalidEntityStateException("Payment method amount must be a non-negative finite value.");
            }
            return new SalePaymentMethod(this);
        }
    }
}
