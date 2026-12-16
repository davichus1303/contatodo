package com.contatodo.application.services;

import com.contatodo.application.dto.request.CreatePaymentMethodRequest;
import com.contatodo.application.dto.request.UpdatePaymentMethodRequest;
import com.contatodo.application.dto.response.PaymentMethodDto;
import com.contatodo.application.mapper.PaymentMethodMapper;
import com.contatodo.application.port.AuthenticatedUserProvider;
import com.contatodo.application.validators.PaymentMethodValidator;
import com.contatodo.domain.entities.PaymentMethod;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.repositories.PaymentMethodRepository;
import com.contatodo.shared.constants.PaymentMethodConstants;
import com.contatodo.shared.constants.ResponseConstants;
import com.contatodo.shared.exceptions.InvalidRequestException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Service containing payment method business logic.
 */
@Service
public class PaymentMethodService {

    private final PaymentMethodRepository paymentMethodRepository;
    private final PaymentMethodMapper paymentMethodMapper;
    private final PaymentMethodValidator paymentMethodValidator;
    private final CompanyService companyService;
    private final AuthenticatedUserProvider authenticatedUserProvider;

    /**
     * Creates a payment method service.
     *
     * @param paymentMethodRepository Payment method repository port.
     * @param paymentMethodMapper Payment method mapper.
     * @param paymentMethodValidator Payment method validator.
     * @param companyService Company service used to resolve the owning company.
     * @param authenticatedUserProvider Authenticated user provider.
     */
    public PaymentMethodService(
            PaymentMethodRepository paymentMethodRepository,
            PaymentMethodMapper paymentMethodMapper,
            PaymentMethodValidator paymentMethodValidator,
            CompanyService companyService,
            AuthenticatedUserProvider authenticatedUserProvider
    ) {
        this.paymentMethodRepository = paymentMethodRepository;
        this.paymentMethodMapper = paymentMethodMapper;
        this.paymentMethodValidator = paymentMethodValidator;
        this.companyService = companyService;
        this.authenticatedUserProvider = authenticatedUserProvider;
    }

    /**
     * Retrieves every non-deleted payment method of the resolved company, regardless of
     * its active flag.
     *
     * @param requestedCompanyOid Company identifier supplied in the request.
     * @return List of payment method responses.
     */
    public List<PaymentMethodDto> getPaymentMethods(String requestedCompanyOid) {
        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        List<PaymentMethod> paymentMethods = paymentMethodRepository.findAllNotDeletedByCompany(companyOid);
        return paymentMethodMapper.toResponseList(paymentMethods);
    }

    /**
     * Creates a new payment method for the resolved company.
     *
     * <p>A payment method is unique by name inside its company. Deleted payment methods do not
     * reserve their name, so only non-deleted payment methods are checked. Persistence
     * failures are formatted and propagated to the global exception handler.</p>
     *
     * @param request Create payment method request.
     * @return Created payment method response.
     * @throws InvalidRequestException when the name already exists or the payment method cannot be saved.
     */
    public PaymentMethodDto createPaymentMethod(CreatePaymentMethodRequest request) {
        paymentMethodValidator.validateCreateRequest(request);
        CompanyOid companyOid = companyService.resolveRequiredCompanyOid(request.getCompanyOid());

        if (paymentMethodRepository.findNotDeletedByCompanyAndName(companyOid, request.getName()).isPresent()) {
            throw new InvalidRequestException(
                    ResponseConstants.VALIDATION_ERROR_MESSAGE,
                    List.of(PaymentMethodConstants.NAME_ALREADY_EXISTS_ERROR)
            );
        }

        PaymentMethod paymentMethod = paymentMethodMapper.toEntity(
                request,
                companyOid.value(),
                authenticatedUserProvider.getCurrentUserOid()
        );
        PaymentMethod savedPaymentMethod = savePaymentMethod(paymentMethod, PaymentMethodConstants.CREATE_ERROR);
        enforceSingleDefault(companyOid, savedPaymentMethod, PaymentMethodConstants.CREATE_ERROR);
        return paymentMethodMapper.toResponse(savedPaymentMethod);
    }

    /**
     * Updates an existing payment method.
     *
     * <p>The payment method is resolved and validated before anything is written. The
     * full persisted object returned by the validator is used to apply the
     * requested changes, and the update date is refreshed. Persistence failures
     * are formatted and propagated to the global exception handler.</p>
     *
     * @param paymentMethodOid Payment method identifier to update.
     * @param requestedCompanyOid Company identifier supplied in the request.
     * @param request Update payment method request.
     * @return Updated payment method response.
     * @throws InvalidRequestException when the payment method does not exist or cannot be saved.
     */
    public PaymentMethodDto updatePaymentMethod(String paymentMethodOid, String requestedCompanyOid, UpdatePaymentMethodRequest request) {
        paymentMethodValidator.validateUpdateRequest(request);

        CompanyOid sourceCompanyOid = companyService.resolveRequiredCompanyOid(requestedCompanyOid);
        CompanyOid targetCompanyOid = resolveTargetCompanyOid(sourceCompanyOid, request.getCompanyOid());
        PaymentMethod existingPaymentMethod = paymentMethodValidator.requireExisting(sourceCompanyOid, paymentMethodOid);
        PaymentMethod updatedPaymentMethod = paymentMethodMapper.applyUpdate(existingPaymentMethod, request, targetCompanyOid.value());
        PaymentMethod savedPaymentMethod = savePaymentMethod(updatedPaymentMethod, PaymentMethodConstants.UPDATE_ERROR);
        enforceSingleDefault(targetCompanyOid, savedPaymentMethod, PaymentMethodConstants.UPDATE_ERROR);
        return paymentMethodMapper.toResponse(savedPaymentMethod);
    }

    /**
     * Performs the logical deletion of a payment method.
     *
     * <p>The full persisted object is resolved and validated first; its delete
     * flag is then set and the update date refreshed. Persistence failures are
     * formatted and propagated to the global exception handler.</p>
     *
     * @param paymentMethodOid Payment method identifier to delete.
     * @param requestedCompanyOid Company identifier supplied in the request.
     * @throws InvalidRequestException when the payment method does not exist or cannot be saved.
     */
    public void deletePaymentMethod(String paymentMethodOid, String requestedCompanyOid) {
        CompanyOid companyOid = companyService.resolveRequiredCompanyOid(requestedCompanyOid);
        PaymentMethod existingPaymentMethod = paymentMethodValidator.requireExisting(companyOid, paymentMethodOid);
        savePaymentMethod(existingPaymentMethod.markDeleted(), PaymentMethodConstants.DELETE_ERROR);
    }

    /**
     * Resolves the company to persist on an update.
     *
     * <p>The session company always wins. Only a session without a company can
     * target the company supplied in the request body, falling back to the
     * source company resolved from the request parameter.</p>
     *
     * @param sourceCompanyOid Company resolved from the request parameter.
     * @param bodyCompanyOid Optional company identifier supplied in the body.
     * @return Company to persist.
     */
    private CompanyOid resolveTargetCompanyOid(CompanyOid sourceCompanyOid, String bodyCompanyOid) {
        if (bodyCompanyOid == null || bodyCompanyOid.isBlank()) {
            return sourceCompanyOid;
        }
        return companyService.resolveRequiredCompanyOid(bodyCompanyOid);
    }

    /**
     * Ensures only one non-deleted payment method is marked as default per company.
     *
     * <p>When the target method is default, every other non-deleted method of the same
     * company that is currently default is cleared and persisted. The target is excluded
     * by identifier so the newly saved default remains the only one.</p>
     *
     * @param companyOid Owning company of the target method.
     * @param target Saved target payment method.
     * @param errorMessage Message used when clearing another method fails.
     */
    private void enforceSingleDefault(CompanyOid companyOid, PaymentMethod target, String errorMessage) {
        if (!Boolean.TRUE.equals(target.getIsDefault())) {
            return;
        }
        List<PaymentMethod> companyMethods = paymentMethodRepository.findAllNotDeletedByCompany(companyOid);
        for (PaymentMethod method : companyMethods) {
            if (method.getId() != null && method.getId().equals(target.getId())) {
                continue;
            }
            if (Boolean.TRUE.equals(method.getIsDefault())) {
                savePaymentMethod(method.clearDefault(), errorMessage);
            }
        }
    }

    /**
     * Saves a payment method translating persistence failures into a formatted request
     * error handled by the global exception handler.
     *
     * @param paymentMethod Payment method to save.
     * @param errorMessage Message used when the save fails.
     * @return Saved payment method.
     * @throws InvalidRequestException when the save fails.
     */
    private PaymentMethod savePaymentMethod(PaymentMethod paymentMethod, String errorMessage) {
        try {
            return paymentMethodRepository.save(paymentMethod);
        } catch (RuntimeException exception) {
            throw new InvalidRequestException(
                    ResponseConstants.VALIDATION_ERROR_MESSAGE,
                    List.of(errorMessage)
            );
        }
    }
}
