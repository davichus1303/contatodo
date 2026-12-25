package com.contatodo.application.validators;

import com.contatodo.application.dto.request.CreateDealRequest;
import com.contatodo.application.dto.request.UpdateDealRequest;
import com.contatodo.shared.constants.DealConstants;
import com.contatodo.shared.constants.ResponseConstants;
import com.contatodo.shared.exceptions.InvalidRequestException;
import com.contatodo.shared.validators.FieldValidator;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for {@link DealValidator} using the shared {@link FieldValidator}.
 */
class DealValidatorTest {

    private final DealValidator validator = new DealValidator(new FieldValidator());

    @Test
    void acceptsACompleteCreateRequest() {
        assertDoesNotThrow(() -> validator.validateCreateRequest(validCreateRequest()));
    }

    @Test
    void reportsEveryMissingCreateFieldUsingSharedConstants() {
        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> validator.validateCreateRequest(new CreateDealRequest())
        );

        assertEquals(ResponseConstants.VALIDATION_ERROR_MESSAGE, exception.getMessage());
        assertEquals(List.of(
                DealConstants.PRODUCT_OID_REQUIRED,
                DealConstants.UNIT_OF_MEASURE_OID_REQUIRED,
                DealConstants.PRICE_REQUIRED,
                DealConstants.QUANTITY_REQUIRED
        ), exception.getDetails());
    }

    @Test
    void acceptsACreateRequestWithoutCompanyOidForSessionScopedWrites() {
        CreateDealRequest request = validCreateRequest();
        request.setCompanyOid(null);

        assertDoesNotThrow(() -> validator.validateCreateRequest(request));
    }

    @Test
    void reportsInvalidNumericCreateValuesUsingSharedConstants() {
        CreateDealRequest request = validCreateRequest();
        request.setPrice(Double.NaN);
        request.setQuantity(Double.POSITIVE_INFINITY);

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> validator.validateCreateRequest(request)
        );

        assertEquals(List.of(DealConstants.PRICE_INVALID, DealConstants.QUANTITY_INVALID), exception.getDetails());
    }

    @Test
    void reportsInvalidNumericUpdateValuesUsingSharedConstants() {
        UpdateDealRequest request = new UpdateDealRequest();
        request.setPrice(Double.NEGATIVE_INFINITY);
        request.setQuantity(Double.NaN);

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> validator.validateUpdateRequest(request)
        );

        assertEquals(List.of(DealConstants.PRICE_INVALID, DealConstants.QUANTITY_INVALID), exception.getDetails());
    }

    @Test
    void validatesRequiredStringsWithSharedConstants() {
        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> validator.validateRequiredString("  ", DealConstants.OID_REQUIRED)
        );

        assertEquals(List.of(DealConstants.OID_REQUIRED), exception.getDetails());
    }

    private CreateDealRequest validCreateRequest() {
        CreateDealRequest request = new CreateDealRequest();
        request.setCompanyOid("company-1");
        request.setProductOid("product-1");
        request.setUnitOfMeasureOid("unit-1");
        request.setPrice(10.0);
        request.setQuantity(2.0);
        return request;
    }
}
