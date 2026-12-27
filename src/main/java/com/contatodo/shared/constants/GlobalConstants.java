package com.contatodo.shared.constants;

/**
 * Global application constants.
 */
public final class GlobalConstants {

    public static final String TRANSACTIONS_NOT_SUPPORTED_LOG =
            "Database transactions are not supported by the MongoDB deployment";
    public static final String TRANSACTIONS_NOT_SUPPORTED_MARKER = "transactions are not supported";
    public static final String UNHANDLED_TRANSACTION_LOG =
            "Unhandled transaction exception while processing request";

    private GlobalConstants() {
    }
}
