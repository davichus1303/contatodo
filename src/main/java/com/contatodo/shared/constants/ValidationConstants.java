package com.contatodo.shared.constants;

/**
 * Constants for field validation messages.
 */
public final class ValidationConstants {

    public static final String FIELD_REQUIRED = "Field is required.";
    public static final String FIELD_INVALID_TYPE = "Field has an invalid type.";
    public static final String FIELD_INVALID_LENGTH = "Field has an invalid length.";
    public static final String FIELD_NULL = "Field cannot be null.";
    public static final String FIELD_EMPTY = "Field cannot be empty.";
    public static final String FIELD_INVALID_EMAIL = "Field must be a valid email address.";
    public static final String FIELD_INVALID_PASSWORD = "Password must contain at least one uppercase letter, one symbol, and be at least 8 characters long.";
    public static final String FIELD_INVALID_RANGE = "Invalid date range: start date must be before or equal to end date.";
    public static final String FIELD_MUST_BE_POSITIVE = "Field must be greater than zero.";
    public static final String MONEY_VALUE_NOT_NULL = "Money value must not be null";
    public static final String MONEY_DIVISOR_POSITIVE = "Divisor must be positive";
    public static final String EMAIL_NOT_BLANK = "Email must not be blank";
    public static final String EMAIL_INVALID_FORMAT = "Email has an invalid format";
    public static final String ROLE_NAME_NOT_BLANK = "Role name is required";
    public static final String PERMISSIONS_REQUIRED = "Permissions are required";
    public static final String MODULE_IDENTIFIER_NOT_BLANK = "Module identifier is required";
    public static final String MODULE_NAME_NOT_BLANK = "Module name is required";
    public static final String MODULE_LINK_NOT_BLANK = "Module link is required";
    public static final String START_DATE_NOT_BLANK = "Start date is required";
    public static final String END_DATE_NOT_BLANK = "End date is required";

    private ValidationConstants() {
    }
}
