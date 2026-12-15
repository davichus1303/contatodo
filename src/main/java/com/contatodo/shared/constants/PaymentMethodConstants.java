package com.contatodo.shared.constants;

/**
 * Constants for payment method messages.
 */
public final class PaymentMethodConstants {

    public static final String CREATED_SUCCESS = "Payment method created successfully.";
    public static final String UPDATED_SUCCESS = "Payment method updated successfully.";
    public static final String DELETED_SUCCESS = "Payment method deleted successfully.";
    public static final String CREATE_ERROR = "The payment method could not be created";
    public static final String UPDATE_ERROR = "The payment method could not be updated";
    public static final String DELETE_ERROR = "The payment method could not be deleted";
    public static final String NOT_FOUND_ERROR = "Payment method not found";
    public static final String NAME_ALREADY_EXISTS_ERROR = "A payment method with this name already exists for this company";
    public static final String PAYMENT_METHOD_REQUIRED = "Payment method data is required.";
    public static final String NAME_REQUIRED = "Name is required.";

    private PaymentMethodConstants() {
    }
}
