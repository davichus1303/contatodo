package com.contatodo.shared.constants;

/**
 * Constants for acquisition module messages.
 */
public final class AcquisitionConstants {

    public static final String PRODUCT_NAME_REQUIRED = "Product name is required";
    public static final String QUANTITY_GREATER_THAN_ZERO = "Quantity must be greater than zero";
    public static final String REAL_COST_GREATER_THAN_ZERO = "Real cost must be greater than zero";
    public static final String ACQUISITION_TYPE_REQUIRED = "Acquisition type is required";
    public static final String UNIT_OF_MEASURE_REQUIRED = "Unit of measure is required";
    public static final String PACK_SIZE_INVALID = "Pack size must be greater than zero";
    public static final String PACK_SIZE_REQUIRED = "Pack size is required to acquire a pack quantity";
    public static final String BRANCH_QUANTITIES_MISMATCH = "Branch quantities must add up to the acquired quantity";
    public static final String UNKNOWN_LABEL = "Unknown";
    public static final String ACQUISITIONS_PAGE_DEFAULT_SIZE = "10";
    public static final int ACQUISITIONS_PAGE_MAX_SIZE = 100;
    public static final String ACQUISITIONS_SIZE_INVALID = "Size must be between 1 and "
            + ACQUISITIONS_PAGE_MAX_SIZE + ".";
    public static final String CACHE_ACQUISITIONS_PAGE = "acquisitionsPage";
    public static final String CACHE_ACQUISITIONS_SUMMARY = "acquisitionsSummary";

    private AcquisitionConstants() {
    }
}
