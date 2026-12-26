package com.contatodo.shared.constants;

/**
 * Constants for branch messages.
 */
public final class BranchConstants {

    public static final String CREATED_SUCCESS = "Branch created successfully.";
    public static final String UPDATED_SUCCESS = "Branch updated successfully.";
    public static final String DELETED_SUCCESS = "Branch deleted successfully.";
    public static final String CREATE_ERROR = "The branch could not be created";
    public static final String UPDATE_ERROR = "The branch could not be updated";
    public static final String DELETE_ERROR = "The branch could not be deleted";
    public static final String NOT_FOUND_ERROR = "Branch not found";
    public static final String NAME_ALREADY_EXISTS_ERROR = "A branch with this name already exists for this company";
    /**
     * Stable error code returned when a branch still has products with stock.
     * The frontend resolves it to the localized message from its dictionary.
     */
    public static final String BRANCH_WITH_STOCK_ERROR = "BRANCH_WITH_STOCK_ERROR";
    public static final String BRANCH_REQUIRED = "Branch data is required.";
    public static final String NAME_REQUIRED = "Name is required.";

    private BranchConstants() {
    }
}
