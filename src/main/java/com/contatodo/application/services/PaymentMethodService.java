package com.contatodo.application.services;

import com.contatodo.application.dto.request.CreatePaymentMethodRequest;
import com.contatodo.application.dto.request.UpdatePaymentMethodRequest;
import com.contatodo.application.dto.response.PaymentMethodResponse;
import com.contatodo.application.mapper.PaymentMethodMapper;
import com.contatodo.application.port.AuthenticatedUserProvider;
import com.contatodo.application.port.ModulePermissionChecker;
import com.contatodo.application.validators.PaymentMethodValidator;
import com.contatodo.domain.entities.PaymentMethod;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.model.DefaultCatalog;
import com.contatodo.domain.model.ModulePermissionAction;
import com.contatodo.domain.repositories.PaymentMethodRepository;
import com.contatodo.shared.constants.ModuleConstants;
import com.contatodo.shared.constants.PaymentMethodConstants;
import com.contatodo.shared.constants.ResponseConstants;
import com.contatodo.shared.exceptions.InvalidRequestException;
import com.contatodo.shared.utils.PersistenceErrorTranslator;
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
    private final ModulePermissionChecker modulePermissionChecker;

    /**
     * Creates a payment method service.
     *
     * @param paymentMethodRepository Payment method repository port.
     * @param paymentMethodMapper Payment method mapper.
     * @param paymentMethodValidator Payment method validator.
     * @param companyService Company service used to resolve the owning company.
     * @param authenticatedUserProvider Authenticated user provider.
     * @param modulePermissionChecker Module permission checker.
     */
    public PaymentMethodService(
            PaymentMethodRepository paymentMethodRepository,
            PaymentMethodMapper paymentMethodMapper,
            PaymentMethodValidator paymentMethodValidator,
            CompanyService companyService,
            AuthenticatedUserProvider authenticatedUserProvider,
            ModulePermissionChecker modulePermissionChecker
    ) {
        this.paymentMethodRepository = paymentMethodRepository;
        this.paymentMethodMapper = paymentMethodMapper;
        this.paymentMethodValidator = paymentMethodValidator;
        this.companyService = companyService;
        this.authenticatedUserProvider = authenticatedUserProvider;
        this.modulePermissionChecker = modulePermissionChecker;
    }

    /**
     * Retrieves every non-deleted payment method of the resolved company, regardless of
     * its active flag, for catalog administration.
     *
     * @param requestedCompanyOid Company identifier supplied in the request.
     * @return List of payment method responses.
     */
    public List<PaymentMethodResponse> getPaymentMethods(String requestedCompanyOid) {
        modulePermissionChecker.requirePermission(ModuleConstants.PAYMENT_METHODS_LINK, ModulePermissionAction.VIEW);
        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        List<PaymentMethod> paymentMethods = paymentMethodRepository.findAllNotDeletedByCompany(companyOid);
        return paymentMethodMapper.toResponseList(paymentMethods);
    }

    /**
     * Retrieves the active, non-deleted payment methods of the resolved company for sales.
     *
     * <p>The repository query restricts the result to {@code isActive = true} and
     * {@code isDelete = false}. Any authenticated session of the company can read
     * this list without catalog permissions.</p>
     *
     * @param requestedCompanyOid Company identifier supplied in the request.
     * @return List of active, non-deleted payment method responses.
     */
    public List<PaymentMethodResponse> getActivePaymentMethods(String requestedCompanyOid) {
        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        List<PaymentMethod> paymentMethods = paymentMethodRepository.findActiveNotDeletedByCompany(companyOid);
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
    public PaymentMethodResponse createPaymentMethod(CreatePaymentMethodRequest request) {
        modulePermissionChecker.requirePermission(ModuleConstants.PAYMENT_METHODS_LINK, ModulePermissionAction.CREATE);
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
        PaymentMethod savedPaymentMethod = PersistenceErrorTranslator.translate(
                () -> paymentMethodRepository.save(paymentMethod), PaymentMethodConstants.CREATE_ERROR);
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
    public PaymentMethodResponse updatePaymentMethod(String paymentMethodOid, String requestedCompanyOid, UpdatePaymentMethodRequest request) {
        modulePermissionChecker.requirePermission(ModuleConstants.PAYMENT_METHODS_LINK, ModulePermissionAction.UPDATE);
        paymentMethodValidator.validateUpdateRequest(request);

        CompanyOid sourceCompanyOid = companyService.resolveRequiredCompanyOid(requestedCompanyOid);
        CompanyOid targetCompanyOid = companyService.resolveTargetCompanyOid(sourceCompanyOid, request.getCompanyOid());
        PaymentMethod existingPaymentMethod = paymentMethodValidator.requireExisting(sourceCompanyOid, paymentMethodOid);
        PaymentMethod updatedPaymentMethod = paymentMethodMapper.applyUpdate(existingPaymentMethod, request, targetCompanyOid.value());
        PaymentMethod savedPaymentMethod = PersistenceErrorTranslator.translate(
                () -> paymentMethodRepository.save(updatedPaymentMethod), PaymentMethodConstants.UPDATE_ERROR);
        enforceSingleDefault(targetCompanyOid, savedPaymentMethod, PaymentMethodConstants.UPDATE_ERROR);
        return paymentMethodMapper.toResponse(savedPaymentMethod);
    }

    /**
     * Performs the logical deletion of a payment method.
     *
     * <p>The full persisted object is resolved and validated first. The default
     * payment method cannot be deleted: another method must be set as default
     * before removing it. Once that check passes, its delete flag is set and
     * the update date refreshed. Persistence failures are formatted and
     * propagated to the global exception handler.</p>
     *
     * @param paymentMethodOid Payment method identifier to delete.
     * @param requestedCompanyOid Company identifier supplied in the request.
     * @throws InvalidRequestException when the payment method does not exist, is the
     *                                  default method, or cannot be saved.
     */
    public void deletePaymentMethod(String paymentMethodOid, String requestedCompanyOid) {
        modulePermissionChecker.requirePermission(ModuleConstants.PAYMENT_METHODS_LINK, ModulePermissionAction.DELETE);
        CompanyOid companyOid = companyService.resolveRequiredCompanyOid(requestedCompanyOid);
        PaymentMethod existingPaymentMethod = paymentMethodValidator.requireExisting(companyOid, paymentMethodOid);
        if (existingPaymentMethod.isDefault()) {
            throw new InvalidRequestException(
                    PaymentMethodConstants.DEFAULT_CANNOT_BE_DELETED_ERROR,
                    List.of(PaymentMethodConstants.DEFAULT_CANNOT_BE_DELETED_ERROR)
            );
        }
        PersistenceErrorTranslator.translate(
                () -> paymentMethodRepository.save(existingPaymentMethod.markDeleted()),
                PaymentMethodConstants.DELETE_ERROR);
    }

    /**
     * Ensures only one non-deleted payment method is marked as default per company.
     *
     * <p>The single-default rule lives in {@link DefaultCatalog}: when the target
     * method is default, the catalog resolves the other defaults that must be
     * cleared. The service only loads the company methods and persists the
     * transitions returned by the domain.</p>
     *
     * @param companyOid Owning company of the target method.
     * @param target Saved target payment method.
     * @param errorMessage Message used when clearing another method fails.
     */
    private void enforceSingleDefault(CompanyOid companyOid, PaymentMethod target, String errorMessage) {
        if (!target.isDefault()) {
            return;
        }
        List<PaymentMethod> companyMethods = paymentMethodRepository.findAllNotDeletedByCompany(companyOid);
        for (PaymentMethod method : DefaultCatalog.of(companyMethods).defaultsToClearFor(target)) {
            PersistenceErrorTranslator.translate(
                    () -> paymentMethodRepository.save(method), errorMessage);
        }
    }
}
