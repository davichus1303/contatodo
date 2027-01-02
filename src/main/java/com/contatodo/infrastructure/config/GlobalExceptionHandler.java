package com.contatodo.infrastructure.config;

import com.contatodo.domain.exception.InvalidEntityStateException;
import com.contatodo.shared.constants.GlobalConstants;
import com.contatodo.shared.constants.ResponseConstants;
import com.contatodo.shared.exceptions.AccessDeniedException;
import com.contatodo.shared.exceptions.AuthenticationException;
import com.contatodo.shared.exceptions.InsufficientStockException;
import com.contatodo.shared.exceptions.InvalidDateRangeException;
import com.contatodo.shared.exceptions.InvalidRequestException;
import com.contatodo.shared.exceptions.ResourceNotFoundException;
import com.contatodo.shared.exceptions.SaleWithoutProfitException;
import com.contatodo.shared.exceptions.UserAlreadyExistsException;
import com.contatodo.shared.response.ErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;

/**
 * Global exception handler that translates domain and application exceptions
 * into uniform HTTP error responses.
 *
 * <p>Every handler keeps the pre-existing API contract: same HTTP status codes
 * and {@link ErrorResponse} payload shape. Unexpected errors are logged with
 * full detail server-side but never leaked to the client.</p>
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Handles invalid request exceptions.
     *
     * @param exception Invalid request exception.
     * @return 400 response with field details.
     */
    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRequestException(InvalidRequestException exception) {
        return buildResponse(HttpStatus.BAD_REQUEST, exception.getMessage(), exception.getDetails());
    }

    /**
     * Handles domain invariant violations raised while building entities.
     *
     * @param exception Invalid entity state exception.
     * @return 400 response.
     */
    @ExceptionHandler(InvalidEntityStateException.class)
    public ResponseEntity<ErrorResponse> handleInvalidEntityStateException(InvalidEntityStateException exception) {
        return buildResponse(HttpStatus.BAD_REQUEST, exception.getMessage(), List.of());
    }

    /**
     * Handles optimistic locking conflicts raised when a persisted document was
     * modified by a concurrent process between read and write.
     *
     * @param exception Optimistic locking failure exception.
     * @return 409 response asking the client to retry.
     */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponse> handleOptimisticLockingFailureException(
            OptimisticLockingFailureException exception) {
        return buildResponse(HttpStatus.CONFLICT, ResponseConstants.CONCURRENT_MODIFICATION_MESSAGE, List.of());
    }

    /**
     * Handles invalid date range exceptions.
     *
     * @param exception Invalid date range exception.
     * @return 400 response.
     */
    @ExceptionHandler(InvalidDateRangeException.class)
    public ResponseEntity<ErrorResponse> handleInvalidDateRangeException(InvalidDateRangeException exception) {
        return buildResponse(HttpStatus.BAD_REQUEST, exception.getMessage(), List.of());
    }

    /**
     * Handles resource not found exceptions raised for any domain resource.
     *
     * @param exception Resource not found exception.
     * @return 404 response.
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleResourceNotFoundException(ResourceNotFoundException exception) {
        return buildResponse(HttpStatus.NOT_FOUND, exception.getMessage(), List.of());
    }

    /**
     * Handles user already exists exceptions.
     *
     * @param exception User already exists exception.
     * @return 409 response.
     */
    @ExceptionHandler(UserAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleUserAlreadyExistsException(UserAlreadyExistsException exception) {
        return buildResponse(HttpStatus.CONFLICT, exception.getMessage(), List.of());
    }

    /**
     * Handles authentication exceptions.
     *
     * @param exception Authentication exception.
     * @return 401 response.
     */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthenticationException(AuthenticationException exception) {
        return buildResponse(HttpStatus.UNAUTHORIZED, exception.getMessage(), List.of());
    }

    /**
     * Handles access denied exceptions.
     *
     * @param exception Access denied exception.
     * @return 403 response.
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDeniedException(AccessDeniedException exception) {
        return buildResponse(HttpStatus.FORBIDDEN, exception.getMessage(), List.of());
    }

    /**
     * Handles insufficient stock exceptions.
     *
     * @param exception Insufficient stock exception.
     * @return 400 response.
     */
    @ExceptionHandler(InsufficientStockException.class)
    public ResponseEntity<ErrorResponse> handleInsufficientStockException(InsufficientStockException exception) {
        return buildResponse(HttpStatus.BAD_REQUEST, exception.getMessage(), List.of());
    }

    /**
     * Handles sale without profit exceptions.
     *
     * @param exception Sale without profit exception.
     * @return 400 response.
     */
    @ExceptionHandler(SaleWithoutProfitException.class)
    public ResponseEntity<ErrorResponse> handleSaleWithoutProfitException(SaleWithoutProfitException exception) {
        return buildResponse(HttpStatus.BAD_REQUEST, exception.getMessage(), List.of());
    }

    /**
     * Handles transaction errors and maps unsupported-transactions to a stable code.
     *
     * @param exception Transaction exception.
     * @return 500 response with a stable error code when transactions are unsupported.
     */
    @ExceptionHandler(org.springframework.transaction.TransactionException.class)
    public ResponseEntity<ErrorResponse> handleTransactionException(
            org.springframework.transaction.TransactionException exception) {
        if (isTransactionNotSupported(exception)) {
            log.error(GlobalConstants.TRANSACTIONS_NOT_SUPPORTED_LOG, exception);
            return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, ResponseConstants.DB_TRANSACTIONS_NOT_SUPPORTED, List.of());
        }
        log.error(GlobalConstants.UNHANDLED_TRANSACTION_LOG, exception);
        return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, ResponseConstants.VALIDATION_ERROR_MESSAGE, List.of());
    }

    /**
     * Handles unexpected exceptions. The original cause is logged for
     * observability; only an opaque message reaches the client.
     *
     * @param exception Unexpected exception.
     * @return 500 response.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception exception) {
        if (isTransactionNotSupported(exception)) {
            log.error(GlobalConstants.TRANSACTIONS_NOT_SUPPORTED_LOG, exception);
            return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, ResponseConstants.DB_TRANSACTIONS_NOT_SUPPORTED, List.of());
        }
        log.error("Unhandled exception while processing request", exception);
        return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, ResponseConstants.VALIDATION_ERROR_MESSAGE, List.of());
    }

    /**
     * Checks whether the exception chain indicates that MongoDB transactions are not supported.
     *
     * @param exception Exception to inspect.
     * @return {@code true} when any cause message contains the unsupported-transactions marker.
     */
    private boolean isTransactionNotSupported(Throwable exception) {
        Throwable current = exception;
        while (current != null) {
            String message = current.getMessage();
            if (message != null && message.toLowerCase().contains(GlobalConstants.TRANSACTIONS_NOT_SUPPORTED_MARKER)) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    /**
     * Builds a uniform error response entity.
     *
     * @param status HTTP status to return.
     * @param message Error message exposed to the client.
     * @param details Optional list of error details.
     * @return Error response wrapped in an entity with the given status.
     */
    private ResponseEntity<ErrorResponse> buildResponse(HttpStatus status, String message, List<String> details) {
        ErrorResponse response = ErrorResponse.of(status.value(), message, details);
        return ResponseEntity.status(status).body(response);
    }
}
