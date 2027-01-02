package com.contatodo.shared.constants;

/**
 * Constants for module module messages and identifiers.
 *
 * <p>The link is the stable identifier of a module: the module identifier itself
 * is generated per database, so it can never be hardcoded in source.</p>
 *
 * @see com.contatodo.infrastructure.security.ModulePermissionCheckerAdapter
 */
public final class ModuleConstants {

    public static final String MODULE_CREATED = "Module created successfully.";
    public static final String MODULE_NOT_FOUND = "Module not found.";
    public static final String MODULE_NAME_REQUIRED = "Module name is required.";
    public static final String MODULE_LINK_REQUIRED = "Module link is required.";

    public static final String USERS_LINK = "/users";
    public static final String PRODUCTS_LINK = "/products";
    public static final String SALES_LINK = "/sales";
    public static final String ACQUISITIONS_LINK = "/acquisitions";
    public static final String ACQUISITION_TYPES_LINK = "/acquisition-type-catalog";
    public static final String BRANCH_LINK = "/branch";
    public static final String COMPANIES_LINK = "/companies";
    public static final String DEALS_LINK = "/deals-catalog";
    public static final String EXPENSES_LINK = "/expenses";
    public static final String MODULES_LINK = "/modules";
    public static final String PAYMENT_METHODS_LINK = "/payment-method-catalog";
    public static final String PRODUCT_TRANSFER_LINK = "/product-transfer";
    public static final String ROLES_LINK = "/roles";
    public static final String UNITS_OF_MEASURE_LINK = "/unit-of-measure-catalog";
    public static final String SALES_HISTORY_LINK = "/sales-history";

    private ModuleConstants() {
    }
}
