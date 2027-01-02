package com.contatodo.adapters.outbound.persistence;

/**
 * MongoDB field names and identifiers used by the sale persistence adapter.
 */
public final class SalePersistenceConstants {

    public static final String ID_FIELD = "_id";
    public static final String SALE_NUMBER_FIELD = "saleNumber";
    public static final String SALE_DATE_FIELD = "saleDate";
    public static final String TOTAL_SALE_PRICE_FIELD = "totalSalePrice";
    public static final String COMPANY_OID_FIELD = "companyOid";
    public static final String BRANCH_OID_FIELD = "branchOid";
    public static final String PRODUCT_NAME_FIELD = "productName";
    public static final String PRODUCTS_PRODUCT_NAME_FIELD = "products.productName";
    public static final String SEQUENCE_VALUE_FIELD = "value";
    public static final String SALE_NUMBER_SEQUENCE_ID = "sale-number";
    public static final String REGEX_CASE_INSENSITIVE = "i";

    private SalePersistenceConstants() {
    }
}
