package com.contatodo.application.validators;

import com.contatodo.application.dto.request.CreateSaleProductRequest;
import com.contatodo.application.dto.request.CreateSaleRequest;
import com.contatodo.shared.constants.SaleConstants;
import com.contatodo.shared.exceptions.InvalidRequestException;
import com.contatodo.shared.validators.FieldValidator;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link SaleValidator} product line rules.
 */
class SaleValidatorTest {

    private final SaleValidator validator = new SaleValidator(new FieldValidator());

    private CreateSaleProductRequest product() {
        CreateSaleProductRequest product = new CreateSaleProductRequest();
        product.setProductOid("product-1");
        product.setQuantity(2);
        product.setUnitOfMeasureOid("uom-1");
        product.setPartialPrice(40.0);
        return product;
    }

    private CreateSaleRequest request() {
        CreateSaleRequest request = new CreateSaleRequest();
        request.setProducts(List.of(product()));
        return request;
    }

    @Test
    void acceptsARequestWithProductLines() {
        assertDoesNotThrow(() -> validator.validateCreateRequest(request()));
    }

    @Test
    void rejectsARequestWithoutProducts() {
        CreateSaleRequest request = new CreateSaleRequest();

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> validator.validateCreateRequest(request)
        );

        assertTrue(exception.getDetails().contains(SaleConstants.SALE_PRODUCTS_REQUIRED));
    }

    @Test
    void rejectsAProductLineWithoutIdentifier() {
        CreateSaleRequest request = request();
        request.getProducts().get(0).setProductOid(null);

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> validator.validateCreateRequest(request)
        );

        assertTrue(exception.getDetails().stream()
                .anyMatch(detail -> detail.contains(SaleConstants.SALE_PRODUCT_OID_REQUIRED)));
    }

    @Test
    void rejectsANonPositiveQuantity() {
        CreateSaleRequest request = request();
        request.getProducts().get(0).setQuantity(0);

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> validator.validateCreateRequest(request)
        );

        assertTrue(exception.getDetails().stream()
                .anyMatch(detail -> detail.contains(SaleConstants.SALE_QUANTITY_REQUIRED)));
    }

    @Test
    void rejectsANegativePartialPrice() {
        CreateSaleRequest request = request();
        request.getProducts().get(0).setPartialPrice(-1.0);

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> validator.validateCreateRequest(request)
        );

        assertTrue(exception.getDetails().stream()
                .anyMatch(detail -> detail.contains(SaleConstants.SALE_PARTIAL_PRICE_REQUIRED)));
    }
}
