package com.contatodo.application.validators;

import com.contatodo.application.dto.ProductBranchDto;
import com.contatodo.application.dto.request.CreateProductRequest;
import com.contatodo.application.dto.request.UpdateProductRequest;
import com.contatodo.shared.constants.ProductConstants;
import com.contatodo.shared.exceptions.InvalidRequestException;
import com.contatodo.shared.validators.FieldValidator;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link ProductValidator} unit of measure requirements.
 */
class ProductValidatorTest {

    private final ProductValidator validator = new ProductValidator(new FieldValidator());

    private CreateProductRequest createRequest(List<String> unitOfMeasures) {
        CreateProductRequest request = new CreateProductRequest();
        request.setName("Cafe");
        request.setDescription("Grano de cafe");
        request.setUnitOfMeasures(unitOfMeasures);
        request.setStock(10);
        request.setRealCost(100.0);
        request.setUnitRealCost(10.0);
        request.setUnitPublicCost(15.0);
        return request;
    }

    private UpdateProductRequest updateRequest(List<String> unitOfMeasures) {
        UpdateProductRequest request = new UpdateProductRequest();
        request.setUnitOfMeasures(unitOfMeasures);
        return request;
    }

    @Test
    void createRequestAcceptsAProductWithUnitsOfMeasure() {
        assertDoesNotThrow(() -> validator.validateCreateRequest(createRequest(List.of("uom-1"))));
    }

    @Test
    void createRequestRejectsMissingUnitsOfMeasure() {
        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> validator.validateCreateRequest(createRequest(null))
        );

        assertTrue(exception.getDetails().contains(ProductConstants.PRODUCT_UNIT_OF_MEASURE_REQUIRED));
    }

    @Test
    void createRequestRejectsAnEmptyUnitsOfMeasureList() {
        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> validator.validateCreateRequest(createRequest(List.of()))
        );

        assertTrue(exception.getDetails().contains(ProductConstants.PRODUCT_UNIT_OF_MEASURE_REQUIRED));
    }

    @Test
    void createRequestRejectsBlankUnitsOfMeasureEntries() {
        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> validator.validateCreateRequest(createRequest(List.of("uom-1", "  ")))
        );

        assertTrue(exception.getDetails().contains(ProductConstants.PRODUCT_UNIT_OF_MEASURE_REQUIRED));
    }

    @Test
    void createRequestAcceptsAPositivePackSize() {
        CreateProductRequest request = createRequest(List.of("uom-1"));
        request.setPackSize(12);

        assertDoesNotThrow(() -> validator.validateCreateRequest(request));
    }

    @Test
    void createRequestRejectsANonPositivePackSize() {
        CreateProductRequest request = createRequest(List.of("uom-1"));
        request.setPackSize(0);

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> validator.validateCreateRequest(request)
        );

        assertTrue(exception.getDetails().stream()
                .anyMatch(detail -> detail.contains(ProductConstants.PRODUCT_PACK_SIZE_INVALID)));
    }

    @Test
    void updateRequestRejectsANonPositivePackSize() {
        UpdateProductRequest request = updateRequest(List.of("uom-1"));
        request.setPackSize(-1);

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> validator.validateUpdateRequest(request)
        );

        assertTrue(exception.getDetails().stream()
                .anyMatch(detail -> detail.contains(ProductConstants.PRODUCT_PACK_SIZE_INVALID)));
    }

    @Test
    void updateRequestAcceptsAProductWithUnitsOfMeasure() {
        assertDoesNotThrow(() -> validator.validateUpdateRequest(updateRequest(List.of("uom-1"))));
    }

    @Test
    void updateRequestAcceptsMissingUnitsOfMeasure() {
        assertDoesNotThrow(() -> validator.validateUpdateRequest(updateRequest(null)));
    }

    @Test
    void updateRequestAcceptsAnEmptyUnitsOfMeasureList() {
        assertDoesNotThrow(() -> validator.validateUpdateRequest(updateRequest(List.of())));
    }

    @Test
    void updateRequestRejectsBlankUnitsOfMeasureEntries() {
        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> validator.validateUpdateRequest(updateRequest(List.of("uom-1", "  ")))
        );

        assertTrue(exception.getDetails().contains(ProductConstants.PRODUCT_UNIT_OF_MEASURE_REQUIRED));
    }

    @Test
    void createRequestAcceptsAnAbsentBarcode() {
        CreateProductRequest request = createRequest(List.of("uom-1"));
        request.setBarcode(null);

        assertDoesNotThrow(() -> validator.validateCreateRequest(request));
    }

    @Test
    void createRequestAcceptsABlankBarcode() {
        CreateProductRequest request = createRequest(List.of("uom-1"));
        request.setBarcode("   ");

        assertDoesNotThrow(() -> validator.validateCreateRequest(request));
    }

    @Test
    void createRequestAcceptsABarcodeWithinTheMaximumLength() {
        CreateProductRequest request = createRequest(List.of("uom-1"));
        request.setBarcode("7".repeat(ProductConstants.BARCODE_MAX_LENGTH));

        assertDoesNotThrow(() -> validator.validateCreateRequest(request));
    }

    @Test
    void createRequestRejectsABarcodeLongerThanTheMaximumLength() {
        CreateProductRequest request = createRequest(List.of("uom-1"));
        request.setBarcode("7".repeat(ProductConstants.BARCODE_MAX_LENGTH + 1));

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> validator.validateCreateRequest(request)
        );

        assertTrue(exception.getDetails().stream()
                .anyMatch(detail -> detail.contains(ProductConstants.PRODUCT_BARCODE_INVALID)));
    }

    @Test
    void updateRequestRejectsABarcodeLongerThanTheMaximumLength() {
        UpdateProductRequest request = updateRequest(List.of("uom-1"));
        request.setBarcode("7".repeat(ProductConstants.BARCODE_MAX_LENGTH + 1));

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> validator.validateUpdateRequest(request)
        );

        assertTrue(exception.getDetails().stream()
                .anyMatch(detail -> detail.contains(ProductConstants.PRODUCT_BARCODE_INVALID)));
    }

    @Test
    void createRequestAcceptsAbsentBranches() {
        CreateProductRequest request = createRequest(List.of("uom-1"));
        request.setBranches(null);

        assertDoesNotThrow(() -> validator.validateCreateRequest(request));
    }

    @Test
    void createRequestAcceptsBranchesThatAddUpToTheStock() {
        CreateProductRequest request = createRequest(List.of("uom-1"));
        request.setBranches(List.of(branch("branch-1", 4), branch("branch-2", 6)));

        assertDoesNotThrow(() -> validator.validateCreateRequest(request));
    }

    @Test
    void createRequestRejectsAnEmptyBranchesList() {
        CreateProductRequest request = createRequest(List.of("uom-1"));
        request.setBranches(List.of());

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> validator.validateCreateRequest(request)
        );

        assertTrue(exception.getDetails().contains(ProductConstants.PRODUCT_BRANCH_REQUIRED));
    }

    @Test
    void createRequestRejectsABranchWithoutIdentifier() {
        CreateProductRequest request = createRequest(List.of("uom-1"));
        request.setBranches(List.of(branch("  ", 10)));

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> validator.validateCreateRequest(request)
        );

        assertTrue(exception.getDetails().contains(ProductConstants.PRODUCT_BRANCH_INVALID));
    }

    @Test
    void createRequestRejectsANegativeBranchQuantity() {
        CreateProductRequest request = createRequest(List.of("uom-1"));
        request.setBranches(List.of(branch("branch-1", -1)));

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> validator.validateCreateRequest(request)
        );

        assertTrue(exception.getDetails().contains(ProductConstants.PRODUCT_BRANCH_QUANTITY_INVALID));
    }

    @Test
    void createRequestRejectsADuplicatedBranch() {
        CreateProductRequest request = createRequest(List.of("uom-1"));
        request.setBranches(List.of(branch("branch-1", 4), branch("branch-1", 6)));

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> validator.validateCreateRequest(request)
        );

        assertTrue(exception.getDetails().contains(ProductConstants.PRODUCT_BRANCH_DUPLICATE));
    }

    @Test
    void updateRequestAcceptsAbsentBranches() {
        UpdateProductRequest request = updateRequest(List.of("uom-1"));
        request.setBranches(null);

        assertDoesNotThrow(() -> validator.validateUpdateRequest(request));
    }

    @Test
    void updateRequestRejectsAnEmptyBranchesList() {
        UpdateProductRequest request = updateRequest(List.of("uom-1"));
        request.setBranches(List.of());

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> validator.validateUpdateRequest(request)
        );

        assertTrue(exception.getDetails().contains(ProductConstants.PRODUCT_BRANCH_REQUIRED));
    }

    private ProductBranchDto branch(String branchOid, Integer quantity) {
        ProductBranchDto branch = new ProductBranchDto();
        branch.setBranchOid(branchOid);
        branch.setQuantity(quantity);
        return branch;
    }
}
