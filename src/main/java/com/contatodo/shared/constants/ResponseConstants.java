package com.contatodo.shared.constants;

/**
 * Constants for standard API responses.
 */
public final class ResponseConstants {

    public static final String SUCCESS_MESSAGE = "Success.";
    public static final String VALIDATION_ERROR_MESSAGE = "Received data has errors.";
    public static final String DELETED_MESSAGE = "Deleted successfully.";
    public static final String UPDATED_MESSAGE = "Updated successfully.";
    public static final String CREATED_MESSAGE = "Created successfully.";
    public static final String CONCURRENT_MODIFICATION_MESSAGE =
            "The record was modified by another process. Please retry.";
    public static final String DB_TRANSACTIONS_NOT_SUPPORTED = "CODIGO_DB_NO_TRANSACTIONS";

    private ResponseConstants() {
    }
}
