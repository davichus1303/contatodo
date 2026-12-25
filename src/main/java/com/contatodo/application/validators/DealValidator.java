package com.contatodo.application.validators;

import com.contatodo.application.dto.request.CreateDealRequest;
import com.contatodo.application.dto.request.UpdateDealRequest;
import com.contatodo.shared.constants.DealConstants;
import com.contatodo.shared.constants.ResponseConstants;
import com.contatodo.shared.exceptions.InvalidRequestException;
import com.contatodo.shared.validators.FieldValidator;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Validator for deal requests and identifiers.
 */
@Component
public class DealValidator {

    private final FieldValidator fieldValidator;

    /**
     * Creates a deal validator.
     *
     * @param fieldValidator Shared field validator.
     */
    public DealValidator(FieldValidator fieldValidator) {
        this.fieldValidator = fieldValidator;
    }

    /**
     * Validates the payload required to create a deal.
     *
     * <p>The owning company is resolved from the session token (or the
     * optional request value for root sessions) by {@code CompanyService},
     * so it is not required in the body.</p>
     *
     * @param request Create deal request.
     * @throws InvalidRequestException when required data is missing or invalid.
     */
    public void validateCreateRequest(CreateDealRequest request) {
        if (request == null) {
            throw new InvalidRequestException(
                    ResponseConstants.VALIDATION_ERROR_MESSAGE,
                    List.of(DealConstants.PRODUCT_OID_REQUIRED,
                            DealConstants.UNIT_OF_MEASURE_OID_REQUIRED,
                            DealConstants.PRICE_REQUIRED,
                            DealConstants.QUANTITY_REQUIRED)
            );
        }

        List<String> errors = fieldValidator.createErrorList();
        validateRequiredString(request.getProductOid(), DealConstants.PRODUCT_OID_REQUIRED, errors);
        validateRequiredString(request.getUnitOfMeasureOid(), DealConstants.UNIT_OF_MEASURE_OID_REQUIRED, errors);

        if (request.getPrice() == null) {
            errors.add(DealConstants.PRICE_REQUIRED);
        } else if (request.getPrice().isNaN() || request.getPrice().isInfinite()) {
            errors.add(DealConstants.PRICE_INVALID);
        }

        if (request.getQuantity() == null) {
            errors.add(DealConstants.QUANTITY_REQUIRED);
        } else if (request.getQuantity().isNaN() || request.getQuantity().isInfinite()) {
            errors.add(DealConstants.QUANTITY_INVALID);
        }

        fieldValidator.throwIfHasErrors(errors);
    }

    /**
     * Validates the numeric fields provided in an update request.
     *
     * @param request Update deal request.
     * @throws InvalidRequestException when a provided numeric value is invalid.
     */
    public void validateUpdateRequest(UpdateDealRequest request) {
        List<String> errors = fieldValidator.createErrorList();
        if (request.getPrice() != null && (request.getPrice().isNaN() || request.getPrice().isInfinite())) {
            errors.add(DealConstants.PRICE_INVALID);
        }
        if (request.getQuantity() != null && (request.getQuantity().isNaN() || request.getQuantity().isInfinite())) {
            errors.add(DealConstants.QUANTITY_INVALID);
        }
        fieldValidator.throwIfHasErrors(errors);
    }

    /**
     * Validates that a required string value is present.
     *
     * @param value Value to validate.
     * @param errorMessage Validation error message.
     * @throws InvalidRequestException when the value is null or blank.
     */
    public void validateRequiredString(String value, String errorMessage) {
        List<String> errors = fieldValidator.createErrorList();
        validateRequiredString(value, errorMessage, errors);
        fieldValidator.throwIfHasErrors(errors);
    }

    private void validateRequiredString(String value, String errorMessage, List<String> errors) {
        if (value == null || value.isBlank()) {
            errors.add(errorMessage);
        }
    }
}
