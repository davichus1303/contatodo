package com.contatodo.application.validators;

import com.contatodo.application.dto.request.CreateSalePaymentMethodRequest;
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
     * reported. When payment methods are provided, each line and the total amount
     * are also validated.</p>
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
        validatePaymentMethods(request, errors);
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

    /**
     * Validates the optional payment method lines of a create sale request.
     *
     * <p>When the list is absent or empty, no validation is applied. When present,
     * each line must be non-null and declare a valid identifier, name and a finite
     * non-negative amount. The sum of amounts must match the total sale price
     * computed from the product lines.</p>
     *
     * @param request Create sale request.
     * @param errors Mutable list that accumulates validation messages.
     */
    private void validatePaymentMethods(CreateSaleRequest request, List<String> errors) {
        List<CreateSalePaymentMethodRequest> paymentMethods = request.getPaymentMethods();
        if (paymentMethods == null || paymentMethods.isEmpty()) {
            return;
        }
        for (CreateSalePaymentMethodRequest paymentMethod : paymentMethods) {
            validatePaymentMethod(paymentMethod, errors);
        }
        validatePaymentMethodsTotal(request, paymentMethods, errors);
    }

    /**
     * Validates a single payment method line.
     *
     * @param paymentMethod Payment method line to validate.
     * @param errors Mutable list that accumulates validation messages.
     */
    private void validatePaymentMethod(CreateSalePaymentMethodRequest paymentMethod, List<String> errors) {
        if (paymentMethod == null) {
            errors.add(SaleConstants.SALE_PAYMENT_METHOD_OID_REQUIRED);
            return;
        }
        fieldValidator.validateRequired(
                paymentMethod.getOid(),
                SaleConstants.SALE_PAYMENT_METHOD_OID_REQUIRED,
                errors
        );
        fieldValidator.validateRequired(
                paymentMethod.getName(),
                SaleConstants.SALE_PAYMENT_METHOD_NAME_REQUIRED,
                errors
        );
        if (paymentMethod.getAmount() == null
                || !Double.isFinite(paymentMethod.getAmount())
                || paymentMethod.getAmount() < 0) {
            errors.add(SaleConstants.SALE_PAYMENT_METHOD_AMOUNT_REQUIRED);
        }
    }

    /**
     * Validates that the sum of payment method amounts matches the sale total.
     *
     * <p>The sale total is derived from the partial price of each non-null product
     * line. The comparison uses a small tolerance to absorb floating point drift.</p>
     *
     * @param request Create sale request.
     * @param paymentMethods Payment method lines to sum.
     * @param errors Mutable list that accumulates validation messages.
     */
    private void validatePaymentMethodsTotal(
            CreateSaleRequest request,
            List<CreateSalePaymentMethodRequest> paymentMethods,
            List<String> errors
    ) {
        double productsTotal = 0.0;
        if (request.getProducts() != null) {
            for (CreateSaleProductRequest product : request.getProducts()) {
                if (product != null && product.getPartialPrice() != null
                        && Double.isFinite(product.getPartialPrice())) {
                    productsTotal += product.getPartialPrice();
                }
            }
        }
        double paymentMethodsTotal = 0.0;
        for (CreateSalePaymentMethodRequest paymentMethod : paymentMethods) {
            if (paymentMethod != null && paymentMethod.getAmount() != null
                    && Double.isFinite(paymentMethod.getAmount())) {
                paymentMethodsTotal += paymentMethod.getAmount();
            }
        }
        if (Math.abs(productsTotal - paymentMethodsTotal) > 0.01) {
            errors.add(SaleConstants.SALE_PAYMENT_METHODS_TOTAL_MISMATCH);
        }
    }
}
