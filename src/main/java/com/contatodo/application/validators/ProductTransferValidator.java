package com.contatodo.application.validators;

import com.contatodo.application.dto.request.CreateProductTransferRequest;
import com.contatodo.application.dto.request.ProductTransferItemRequest;
import com.contatodo.application.dto.request.UpdateProductTransferRequest;
import com.contatodo.shared.constants.ProductTransferConstants;
import com.contatodo.shared.constants.ResponseConstants;
import com.contatodo.shared.exceptions.InvalidRequestException;
import com.contatodo.shared.validators.FieldValidator;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Validator for product transfer requests.
 */
@Component
public class ProductTransferValidator {

    private final FieldValidator fieldValidator;

    /**
     * Creates a product transfer validator.
     *
     * @param fieldValidator Shared field validator.
     */
    public ProductTransferValidator(FieldValidator fieldValidator) {
        this.fieldValidator = fieldValidator;
    }

    /**
     * Validates a create product transfer request.
     *
     * @param request Create product transfer request.
     * @throws InvalidRequestException when the request or any line is invalid.
     */
    public void validateCreateRequest(CreateProductTransferRequest request) {
        List<String> errors = fieldValidator.createErrorList();

        if (request == null) {
            errors.add(ProductTransferConstants.TRANSFER_REQUIRED);
            fieldValidator.throwIfHasErrors(errors);
            return;
        }

        validateProducts(request.getProducts(), errors);
        fieldValidator.throwIfHasErrors(errors);
    }

    /**
     * Validates an update product transfer request.
     *
     * <p>The product list is required because the update replaces the stored
     * lines completely.</p>
     *
     * @param request Update product transfer request.
     * @throws InvalidRequestException when the request or any line is invalid.
     */
    public void validateUpdateRequest(UpdateProductTransferRequest request) {
        List<String> errors = fieldValidator.createErrorList();

        if (request == null) {
            errors.add(ProductTransferConstants.TRANSFER_REQUIRED);
            fieldValidator.throwIfHasErrors(errors);
            return;
        }

        validateProducts(request.getProducts(), errors);
        fieldValidator.throwIfHasErrors(errors);
    }

    /**
     * Validates the product lines of a transfer.
     *
     * <p>Every line must reference a product, a positive quantity, a unit of
     * measure and two different branches. Lines moving the same product
     * through the same route are rejected as duplicates; the client is
     * expected to send each route only once.</p>
     *
     * @param products Product lines supplied in the request, may be null or empty.
     * @param errors Error list to append to.
     */
    private void validateProducts(List<ProductTransferItemRequest> products, List<String> errors) {
        if (products == null || products.isEmpty()) {
            errors.add(ProductTransferConstants.TRANSFER_PRODUCTS_REQUIRED);
            return;
        }
        Set<String> seenRoutes = new HashSet<>();
        for (ProductTransferItemRequest item : products) {
            validateItem(item, errors);
            if (item != null && !seenRoutes.add(routeKey(item))) {
                errors.add(ProductTransferConstants.TRANSFER_DUPLICATE_LINE);
            }
        }
    }

    /**
     * Validates a single product line.
     *
     * @param item Product line supplied in the request, may be null.
     * @param errors Error list to append to.
     */
    private void validateItem(ProductTransferItemRequest item, List<String> errors) {
        if (item == null) {
            errors.add(ProductTransferConstants.TRANSFER_REQUIRED);
            return;
        }
        fieldValidator.validateRequired(item.getProductOid(), ProductTransferConstants.TRANSFER_PRODUCT_OID_REQUIRED, errors);
        fieldValidator.validateRequiredPositive(item.getQuantity(), ProductTransferConstants.TRANSFER_QUANTITY_REQUIRED, errors);
        fieldValidator.validateRequired(item.getUnitOfMeasureOid(), ProductTransferConstants.TRANSFER_UNIT_OF_MEASURE_REQUIRED, errors);
        fieldValidator.validateRequired(item.getOriginBranchOid(), ProductTransferConstants.TRANSFER_ORIGIN_BRANCH_REQUIRED, errors);
        fieldValidator.validateRequired(item.getDestinationBranchOid(), ProductTransferConstants.TRANSFER_DESTINATION_BRANCH_REQUIRED, errors);
        if (isSameBranch(item)) {
            errors.add(ProductTransferConstants.TRANSFER_SAME_BRANCH);
        }
    }

    /**
     * Checks whether the line moves stock between the same branch.
     *
     * @param item Product line supplied in the request.
     * @return True when both branch identifiers are present and equal.
     */
    private boolean isSameBranch(ProductTransferItemRequest item) {
        return item.getOriginBranchOid() != null
                && item.getOriginBranchOid().equals(item.getDestinationBranchOid());
    }

    /**
     * Builds the deduplication key of a product line.
     *
     * @param item Product line supplied in the request.
     * @return Key combining product and branch route.
     */
    private String routeKey(ProductTransferItemRequest item) {
        return String.join("|",
                String.valueOf(item.getProductOid()),
                String.valueOf(item.getOriginBranchOid()),
                String.valueOf(item.getDestinationBranchOid()));
    }
}
