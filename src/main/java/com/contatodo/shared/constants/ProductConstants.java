package com.contatodo.shared.constants;

/**
 * Constants for product module messages.
 */
public final class ProductConstants {

    public static final int BARCODE_MAX_LENGTH = 64;

    public static final String PRODUCT_CREATED = "Product created successfully.";
    public static final String PRODUCT_UPDATED = "Product updated successfully.";
    public static final String PRODUCT_NOT_FOUND = "Product not found.";
    public static final String PRODUCT_NAME_REQUIRED = "Product name is required.";
    public static final String PRODUCT_DESCRIPTION_REQUIRED = "Product description is required.";
    public static final String PRODUCT_STOCK_REQUIRED = "Product stock is required.";
    public static final String PRODUCT_REAL_COST_REQUIRED = "Product real cost is required.";
    public static final String PRODUCT_PUBLIC_COST_REQUIRED = "Product public cost is required.";
    public static final String PRODUCT_STOCK_INVALID = "Product stock must be zero or greater.";
    public static final String PRODUCT_COST_INVALID = "Product cost must be zero or greater.";
    public static final String PRODUCT_UNIT_OF_MEASURE_REQUIRED = "At least one unit of measure is required.";
    public static final String PRODUCT_PACK_SIZE_INVALID = "Product pack size must be greater than zero.";
    public static final String PRODUCT_PACK_SIZE_REQUIRED = "Product pack size is required to convert a pack quantity.";
    public static final String PRODUCT_BARCODE_INVALID = "Product barcode is invalid.";
    public static final String PRODUCT_BARCODE_ALREADY_EXISTS = "A product with this barcode already exists.";
    public static final String PRODUCT_BRANCH_REQUIRED = "At least one branch is required when branches are provided.";
    public static final String PRODUCT_BRANCH_INVALID = "Product branch identifier is required.";
    public static final String PRODUCT_BRANCH_QUANTITY_INVALID = "Product branch quantity must be zero or greater.";
    public static final String PRODUCT_BRANCH_DUPLICATE = "Product branch identifiers must be unique.";
    public static final String PRODUCT_BRANCH_NOT_FOUND = "Branch not found or inactive";
    public static final String PRODUCT_BRANCH_STOCK_MISMATCH = "Product stock must equal the sum of the branch quantities.";
    public static final String USER_NOT_FOUND = "User not found.";
    public static final String PRODUCT_PAGE_DEFAULT_INDEX = "0";
    public static final String PRODUCT_PAGE_DEFAULT_SIZE = "10";
    public static final int PRODUCT_PAGE_MAX_SIZE = 100;
    public static final String PRODUCT_PAGE_INVALID = "Page must be zero or greater and size between 1 and "
            + PRODUCT_PAGE_MAX_SIZE + ".";
    public static final String PRODUCT_SORT_INVALID = "Sort field must be one of: name, price, stock.";
    public static final String PRODUCT_SORT_NAME = "name";
    public static final String PRODUCT_SORT_PRICE = "price";
    public static final String PRODUCT_SORT_STOCK = "stock";
    public static final String PRODUCT_SORT_DIRECTION_ASC = "asc";
    public static final String PRODUCT_SORT_DIRECTION_DESC = "desc";
    public static final int PRODUCT_NAME_SEARCH_MAX_LIMIT = 100;
    public static final String PRODUCT_NAME_SEARCH_LIMIT_INVALID = "Limit must be between 1 and "
            + PRODUCT_NAME_SEARCH_MAX_LIMIT + ".";
    public static final String CACHE_PRODUCTS_PAGE = "productsPage";

    private ProductConstants() {
    }
}
