package com.contatodo.adapters.outbound.persistence.document;

/**
 * MongoDB document for a payment method line belonging to a sale.
 */
public class SalePaymentMethodDocument {

    private String oid;
    private String name;
    private Double amount;

    /**
     * Gets the payment method identifier.
     *
     * @return Payment method identifier.
     */
    public String getOid() {
        return oid;
    }

    /**
     * Sets the payment method identifier.
     *
     * @param oid Payment method identifier.
     */
    public void setOid(String oid) {
        this.oid = oid;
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
     * Sets the payment method name snapshot.
     *
     * @param name Payment method name.
     */
    public void setName(String name) {
        this.name = name;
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
     * Sets the amount assigned to this payment method.
     *
     * @param amount Assigned amount.
     */
    public void setAmount(Double amount) {
        this.amount = amount;
    }
}
