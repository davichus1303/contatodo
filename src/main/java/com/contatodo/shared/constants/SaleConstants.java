package com.contatodo.shared.constants;

/**
 * Constants for sale module messages.
 */
public final class SaleConstants {

    public static final String SALE_CREATED = "Sale created successfully.";
    public static final String PRODUCT_NOT_FOUND = "Product not found.";
    public static final String USER_NOT_FOUND = "User not found.";
    public static final String USER_NOT_AUTHENTICATED = "User not authenticated.";
    public static final String PRODUCT_OUT_OF_STOCK = "Product is out of stock.";
    public static final String INSUFFICIENT_STOCK = "Insufficient stock for requested quantity.";
    public static final String PRODUCT_WITHOUT_BRANCHES = "Product has no branches to reduce stock from.";
    public static final String PRODUCT_BRANCH_NOT_ASSIGNED = "Product is not assigned to the requested branch.";
    public static final String INSUFFICIENT_BRANCH_STOCK = "Insufficient branch stock for requested quantity.";
    public static final String BRANCH_MISMATCH = "The sale branch does not match the branch of the session.";
    public static final String SALE_WITHOUT_PROFIT = "Sale must generate profit (total sale price must be greater than total cost).";
    public static final String SALE_PRODUCTS_REQUIRED = "At least one product is required.";
    public static final String SALE_PRODUCT_OID_REQUIRED = "Product identifier is required.";
    public static final String SALE_QUANTITY_REQUIRED = "Quantity is required.";
    public static final String SALE_UNIT_OF_MEASURE_REQUIRED = "Unit of measure is required.";
    public static final String SALE_PARTIAL_PRICE_REQUIRED = "Partial sale price is required.";
    public static final String SALE_PACK_SIZE_REQUIRED = "Product pack size is required to sell a pack quantity.";
    public static final String SALE_PAYMENT_METHOD_OID_REQUIRED = "Payment method identifier is required.";
    public static final String SALE_PAYMENT_METHOD_NAME_REQUIRED = "Payment method name is required.";
    public static final String SALE_PAYMENT_METHOD_AMOUNT_REQUIRED = "Payment method amount must be a non-negative finite value.";
    public static final String SALE_PAYMENT_METHOD_AMOUNT_NOT_NEGATIVE = "Payment method amount must not be negative.";
    public static final String SALE_PRODUCTS_NOT_NULL = "Sale products must not be null";
    public static final String SALE_NUMBER_SEQUENCE_UNAVAILABLE = "Unable to reserve the sale number.";
    public static final String SALE_PAYMENT_METHODS_TOTAL_MISMATCH = "Payment methods total must match the sale total.";
    public static final String SALES_HISTORY_PAGE_DEFAULT_SIZE = "10";
    public static final String SALES_HISTORY_FLAG_DEFAULT = "false";
    public static final int SALES_HISTORY_PAGE_MAX_SIZE = 100;
    public static final String SALES_HISTORY_SIZE_INVALID = "Size must be between 1 and "
            + SALES_HISTORY_PAGE_MAX_SIZE + ".";
    public static final String SALES_HISTORY_SORT_INVALID = "Sort field must be one of: date, total.";
    public static final String SALES_HISTORY_SORT_DATE = "date";
    public static final String SALES_HISTORY_SORT_TOTAL = "total";
    public static final String SALES_HISTORY_SORT_DIRECTION_ASC = "asc";
    public static final String SALES_HISTORY_SORT_DIRECTION_DESC = "desc";
    public static final String CACHE_SALES_HISTORY_PAGE = "salesHistoryPage";
    public static final String CACHE_SALES_HISTORY_SUMMARY = "salesHistorySummary";

    private SaleConstants() {
    }
}
