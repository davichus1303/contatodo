package com.contatodo.application.dto.request;

/**
 * Request DTO for a payment method line included when creating a sale.
 */
public class CreateSalePaymentMethodRequest {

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
     * Gets the payment method name.
     *
     * @return Payment method name.
     */
    public String getName() {
        return name;
    }

    /**
     * Sets the payment method name.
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
