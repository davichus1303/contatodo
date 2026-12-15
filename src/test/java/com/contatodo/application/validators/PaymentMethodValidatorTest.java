package com.contatodo.application.validators;

import com.contatodo.application.dto.request.CreatePaymentMethodRequest;
import com.contatodo.application.dto.request.UpdatePaymentMethodRequest;
import com.contatodo.domain.entities.PaymentMethod;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.repositories.PaymentMethodRepository;
import com.contatodo.shared.constants.PaymentMethodConstants;
import com.contatodo.shared.exceptions.InvalidRequestException;
import com.contatodo.shared.validators.FieldValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link PaymentMethodValidator}.
 */
@ExtendWith(MockitoExtension.class)
class PaymentMethodValidatorTest {

    @Mock
    private PaymentMethodRepository paymentMethodRepository;

    private PaymentMethodValidator paymentMethodValidator;

    @BeforeEach
    void setUp() {
        paymentMethodValidator = new PaymentMethodValidator(paymentMethodRepository, new FieldValidator());
    }

    @Test
    void validateCreateRequestRejectsAMissingRequest() {
        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> paymentMethodValidator.validateCreateRequest(null)
        );

        assertEquals(List.of(PaymentMethodConstants.PAYMENT_METHOD_REQUIRED), exception.getDetails());
    }

    @Test
    void validateCreateRequestRejectsABlankName() {
        CreatePaymentMethodRequest request = new CreatePaymentMethodRequest();
        request.setName(" ");

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> paymentMethodValidator.validateCreateRequest(request)
        );

        assertTrue(exception.getDetails().size() == 1);
    }

    @Test
    void validateCreateRequestAcceptsAValidName() {
        CreatePaymentMethodRequest request = new CreatePaymentMethodRequest();
        request.setName("Cash");

        paymentMethodValidator.validateCreateRequest(request);
    }

    @Test
    void validateUpdateRequestRejectsAMissingRequest() {
        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> paymentMethodValidator.validateUpdateRequest(null)
        );

        assertEquals(List.of(PaymentMethodConstants.PAYMENT_METHOD_REQUIRED), exception.getDetails());
    }

    @Test
    void validateUpdateRequestRejectsABlankName() {
        UpdatePaymentMethodRequest request = new UpdatePaymentMethodRequest();
        request.setName("");

        assertThrows(InvalidRequestException.class, () -> paymentMethodValidator.validateUpdateRequest(request));
    }

    @Test
    void validateUpdateRequestAcceptsAnEmptyBody() {
        paymentMethodValidator.validateUpdateRequest(new UpdatePaymentMethodRequest());
    }

    @Test
    void requireExistingReturnsTheFullPaymentMethod() {
        PaymentMethod paymentMethod = PaymentMethod.builder()
                .id("pm-1")
                .name("Cash")
                .build();
        when(paymentMethodRepository.findNotDeletedByCompanyAndOid(CompanyOid.of("company-1"), "pm-1"))
                .thenReturn(Optional.of(paymentMethod));

        PaymentMethod result = paymentMethodValidator.requireExisting(CompanyOid.of("company-1"), "pm-1");

        assertEquals(paymentMethod, result);
    }

    @Test
    void requireExistingRejectsAMissingPaymentMethod() {
        when(paymentMethodRepository.findNotDeletedByCompanyAndOid(CompanyOid.of("company-1"), "pm-9"))
                .thenReturn(Optional.empty());

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> paymentMethodValidator.requireExisting(CompanyOid.of("company-1"), "pm-9")
        );

        assertEquals(List.of(PaymentMethodConstants.NOT_FOUND_ERROR), exception.getDetails());
    }
}
