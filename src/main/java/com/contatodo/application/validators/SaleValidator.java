package com.contatodo.application.validators;

import com.contatodo.application.dto.request.CreateSaleProductRequest;
import com.contatodo.application.dto.request.CreateSaleRequest;
import com.contatodo.shared.constants.SaleConstants;
import com.contatodo.shared.validators.FieldValidator;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Validator for sale request DTOs.
 */
@Component
public class SaleValidator {

    private final FieldValidator fieldValidator;

    /**
     * Creates a sale validator.
     *
     * @param fieldValidator Shared field validator.
     */
    public SaleValidator(FieldValidator fieldValidator) {
        this.fieldValidator = fieldValidator;
    }

    /**
     * Validates a create sale request.
     *
     * <p>The request must contain at least one product line. Each provided line is
     * validated individually and all detected errors are accumulated before being
     * reported.</p>
     *
     * @param request Create sale request.
     * @throws com.contatodo.shared.exceptions.InvalidRequestException if any
     *         validation rule is violated.
     */
    public void validateCreateRequest(CreateSaleRequest request) {
        List<String> errors = fieldValidator.createErrorList();
        if (request.getProducts() == null || request.getProducts().isEmpty()) {
            errors.add(SaleConstants.SALE_PRODUCTS_REQUIRED);
        } else {
            request.getProducts().forEach(product -> validateProduct(product, errors));
        }
        fieldValidator.throwIfHasErrors(errors);
    }

    /**
     * Validates a single product line inside a create sale request.
     *
     * <p>Checks that the line is present and that its product, quantity, unit of
     * measure and partial price satisfy the sale invariants. Errors are appended to
     * the shared {@code errors} list instead of throwing immediately, allowing the
     * caller to report all issues at once.</p>
     *
     * @param product Product line to validate.
     * @param errors Mutable list that accumulates validation messages.
     */
    private void validateProduct(CreateSaleProductRequest product, List<String> errors) {
        if (product == null) {
            errors.add(SaleConstants.SALE_PRODUCT_OID_REQUIRED);
            return;
        }
        fieldValidator.validateRequired(product.getProductOid(), SaleConstants.SALE_PRODUCT_OID_REQUIRED, errors);
        fieldValidator.validateRequiredPositive(product.getQuantity(), SaleConstants.SALE_QUANTITY_REQUIRED, errors);
        fieldValidator.validateRequired(
                product.getUnitOfMeasureOid(),
                SaleConstants.SALE_UNIT_OF_MEASURE_REQUIRED,
                errors
        );
        fieldValidator.validateNonNegative(product.getPartialPrice(), SaleConstants.SALE_PARTIAL_PRICE_REQUIRED, errors);
    }
}
