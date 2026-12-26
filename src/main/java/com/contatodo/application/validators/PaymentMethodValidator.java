package com.contatodo.application.validators;

import com.contatodo.application.dto.request.CreatePaymentMethodRequest;
import com.contatodo.application.dto.request.UpdatePaymentMethodRequest;
import com.contatodo.domain.entities.PaymentMethod;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.repositories.PaymentMethodRepository;
import com.contatodo.shared.constants.PaymentMethodConstants;
import com.contatodo.shared.constants.ResponseConstants;
import com.contatodo.shared.exceptions.InvalidRequestException;
import com.contatodo.shared.validators.FieldValidator;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Validator for payment method requests and identifiers.
 */
@Component
public class PaymentMethodValidator {

    private final PaymentMethodRepository paymentMethodRepository;
    private final FieldValidator fieldValidator;

    /**
     * Creates a payment method validator.
     *
     * @param paymentMethodRepository Payment method repository port.
     * @param fieldValidator Shared field validator.
     */
    public PaymentMethodValidator(PaymentMethodRepository paymentMethodRepository, FieldValidator fieldValidator) {
        this.paymentMethodRepository = paymentMethodRepository;
        this.fieldValidator = fieldValidator;
    }

    /**
     * Validates a create payment method request.
     *
     * @param request Create payment method request.
     * @throws InvalidRequestException when the request is missing or the name is blank.
     */
    public void validateCreateRequest(CreatePaymentMethodRequest request) {
        List<String> errors = fieldValidator.createErrorList();

        if (request == null) {
            errors.add(PaymentMethodConstants.PAYMENT_METHOD_REQUIRED);
            fieldValidator.throwIfHasErrors(errors);
            return;
        }

        fieldValidator.validateRequired(request.getName(), PaymentMethodConstants.NAME_REQUIRED, errors);
        fieldValidator.throwIfHasErrors(errors);
    }

    /**
     * Validates an update payment method request.
     *
     * <p>Every field is optional; a provided name must not be blank.</p>
     *
     * @param request Update payment method request.
     * @throws InvalidRequestException when the request is missing or a provided name is blank.
     */
    public void validateUpdateRequest(UpdatePaymentMethodRequest request) {
        List<String> errors = fieldValidator.createErrorList();

        if (request == null) {
            errors.add(PaymentMethodConstants.PAYMENT_METHOD_REQUIRED);
            fieldValidator.throwIfHasErrors(errors);
            return;
        }

        if (request.getName() != null) {
            fieldValidator.validateRequired(request.getName(), PaymentMethodConstants.NAME_REQUIRED, errors);
        }

        fieldValidator.throwIfHasErrors(errors);
    }

    /**
     * Resolves a non-deleted payment method owned by the given company.
     *
     * @param companyOid Owning company.
     * @param paymentMethodOid Payment method identifier.
     * @return Full persisted payment method.
     * @throws InvalidRequestException when the payment method does not exist or is deleted.
     */
    public PaymentMethod requireExisting(CompanyOid companyOid, String paymentMethodOid) {
        return paymentMethodRepository.findNotDeletedByCompanyAndOid(companyOid, paymentMethodOid)
                .orElseThrow(() -> new InvalidRequestException(
                        ResponseConstants.VALIDATION_ERROR_MESSAGE,
                        List.of(PaymentMethodConstants.NOT_FOUND_ERROR)
                ));
    }
}
