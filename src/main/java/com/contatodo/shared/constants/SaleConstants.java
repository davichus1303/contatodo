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
    public static final String SALE_WITHOUT_PROFIT = "Sale must generate profit (total sale price must be greater than total cost).";
    public static final String SALE_PRODUCTS_REQUIRED = "At least one product is required.";
    public static final String SALE_PRODUCT_OID_REQUIRED = "Product identifier is required.";
    public static final String SALE_QUANTITY_REQUIRED = "Quantity is required.";
    public static final String SALE_UNIT_OF_MEASURE_REQUIRED = "Unit of measure is required.";
    public static final String SALE_PARTIAL_PRICE_REQUIRED = "Partial sale price is required.";
    public static final String SALE_PACK_SIZE_REQUIRED = "Product pack size is required to sell a pack quantity.";

    private SaleConstants() {
    }
}
