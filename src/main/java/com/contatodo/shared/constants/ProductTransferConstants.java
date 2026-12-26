package com.contatodo.shared.constants;

/**
 * Constants for the product transfer module messages.
 */
public final class ProductTransferConstants {

    public static final String TRANSFER_CREATED = "Product transfer created successfully.";
    public static final String TRANSFER_UPDATED = "Product transfer updated successfully.";
    public static final String TRANSFER_DELETED = "Product transfer deleted successfully.";
    public static final String TRANSFER_CREATE_ERROR = "The product transfer could not be created";
    public static final String TRANSFER_UPDATE_ERROR = "The product transfer could not be updated";
    public static final String TRANSFER_DELETE_ERROR = "The product transfer could not be deleted";
    public static final String TRANSFER_NOT_FOUND = "Product transfer not found.";
    public static final String TRANSFER_ALREADY_DELETED = "Product transfer is already deleted.";
    public static final String TRANSFER_REQUIRED = "Product transfer data is required.";
    public static final String TRANSFER_PRODUCTS_REQUIRED = "At least one product is required.";
    public static final String TRANSFER_PRODUCTS_NOT_NULL = "Product transfer products must not be null";
    public static final String TRANSFER_USER_REQUIRED = "User is required.";
    public static final String TRANSFER_PRODUCT_OID_REQUIRED = "Product identifier is required.";
    public static final String TRANSFER_QUANTITY_REQUIRED = "Quantity is required.";
    public static final String TRANSFER_UNIT_OF_MEASURE_REQUIRED = "Unit of measure is required.";
    public static final String TRANSFER_ORIGIN_BRANCH_REQUIRED = "Origin branch is required.";
    public static final String TRANSFER_DESTINATION_BRANCH_REQUIRED = "Destination branch is required.";
    public static final String TRANSFER_SAME_BRANCH = "Origin and destination branches must be different.";
    public static final String TRANSFER_DUPLICATE_LINE = "Duplicated product transfer line.";
    public static final String PRODUCT_NOT_FOUND = "Product not found.";
    public static final String BRANCH_NOT_FOUND = "Branch not found or inactive for this company.";
    public static final String PACK_SIZE_REQUIRED = "Product pack size is required to transfer a pack quantity.";
    public static final String TRANSFER_PAGE_DEFAULT_SIZE = "10";
    public static final int TRANSFER_PAGE_MAX_SIZE = 100;
    public static final String TRANSFER_SIZE_INVALID = "Size must be between 1 and "
            + TRANSFER_PAGE_MAX_SIZE + ".";
    public static final String TRANSFER_SORT_INVALID = "Sort field must be one of: date.";
    public static final String TRANSFER_SORT_DATE = "date";
    public static final String TRANSFER_SORT_DIRECTION_ASC = "asc";
    public static final String TRANSFER_SORT_DIRECTION_DESC = "desc";

    private ProductTransferConstants() {
    }
}
