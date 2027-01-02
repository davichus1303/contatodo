package com.contatodo.shared.utils;

import com.contatodo.shared.constants.ResponseConstants;
import com.contatodo.shared.exceptions.InvalidRequestException;

import java.util.List;
import java.util.function.Supplier;

/**
 * Translates persistence failures into the standard request error format.
 */
public final class PersistenceErrorTranslator {

    private PersistenceErrorTranslator() {
    }

    /**
     * Executes a persistence operation, translating failures into a formatted
     * request error handled by the global exception handler.
     *
     * @param <T> Operation result type.
     * @param saveAction Persistence operation to execute.
     * @param errorMessage Message used when the operation fails.
     * @return Result of the persistence operation.
     * @throws InvalidRequestException when the operation fails.
     */
    public static <T> T translate(Supplier<T> saveAction, String errorMessage) {
        try {
            return saveAction.get();
        } catch (RuntimeException exception) {
            throw new InvalidRequestException(
                    ResponseConstants.VALIDATION_ERROR_MESSAGE,
                    List.of(errorMessage)
            );
        }
    }
}
