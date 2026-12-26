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
import com.contatodo.domain.model.ModulePermissionAction;
import com.contatodo.domain.repositories.PaymentMethodRepository;
import com.contatodo.shared.constants.AuthConstants;
import com.contatodo.shared.constants.ModuleConstants;
import com.contatodo.shared.constants.PaymentMethodConstants;
import com.contatodo.shared.exceptions.AccessDeniedException;
import com.contatodo.shared.exceptions.InvalidRequestException;
import com.contatodo.shared.exceptions.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link PaymentMethodService}.
 */
@ExtendWith(MockitoExtension.class)
class PaymentMethodServiceTest {

    @Mock
    private PaymentMethodRepository paymentMethodRepository;

    @Mock
    private PaymentMethodMapper paymentMethodMapper;

    @Mock
    private PaymentMethodValidator paymentMethodValidator;

    @Mock
    private CompanyService companyService;

    @Mock
    private AuthenticatedUserProvider authenticatedUserProvider;

    @Mock
    private ModulePermissionChecker modulePermissionChecker;

    private PaymentMethodService paymentMethodService;

    @BeforeEach
    void setUp() {
        paymentMethodService = new PaymentMethodService(
                paymentMethodRepository,
                paymentMethodMapper,
                paymentMethodValidator,
                companyService,
                authenticatedUserProvider,
                modulePermissionChecker
        );
        lenient().when(companyService.resolveTargetCompanyOid(any(), any())).thenAnswer(invocation -> {
            CompanyOid sourceCompanyOid = invocation.getArgument(0);
            String bodyCompanyOid = invocation.getArgument(1);
            if (bodyCompanyOid == null || bodyCompanyOid.isBlank()) {
                return sourceCompanyOid;
            }
            return companyService.resolveRequiredCompanyOid(bodyCompanyOid);
        });
    }

    @Test
    void getPaymentMethodsResolvesTheCompanyAndReturnsEveryNonDeletedPaymentMethod() {
        PaymentMethod paymentMethod = paymentMethod();
        PaymentMethodResponse response = response();
        when(companyService.resolveReadCompanyOid("param-company"))
                .thenReturn(CompanyOid.of("resolved-company"));
        when(paymentMethodRepository.findAllNotDeletedByCompany(CompanyOid.of("resolved-company")))
                .thenReturn(List.of(paymentMethod));
        when(paymentMethodMapper.toResponseList(List.of(paymentMethod))).thenReturn(List.of(response));

        List<PaymentMethodResponse> result = paymentMethodService.getPaymentMethods("param-company");

        assertEquals(List.of(response), result);
        verify(paymentMethodRepository).findAllNotDeletedByCompany(CompanyOid.of("resolved-company"));
    }

    @Test
    void getPaymentMethodsRequiresTheViewPermission() {
        doThrow(new AccessDeniedException(AuthConstants.ACCESS_DENIED))
                .when(modulePermissionChecker)
                .requirePermission(ModuleConstants.PAYMENT_METHODS_LINK, ModulePermissionAction.VIEW);

        assertThrows(AccessDeniedException.class,
                () -> paymentMethodService.getPaymentMethods("param-company"));
        verify(companyService, never()).resolveReadCompanyOid(any());
    }

    @Test
    void getActivePaymentMethodsUsesTheActiveRepositoryQueryWithoutModulePermission() {
        PaymentMethod paymentMethod = paymentMethod();
        PaymentMethodResponse response = response();
        when(companyService.resolveReadCompanyOid("param-company"))
                .thenReturn(CompanyOid.of("resolved-company"));
        when(paymentMethodRepository.findActiveNotDeletedByCompany(CompanyOid.of("resolved-company")))
                .thenReturn(List.of(paymentMethod));
        when(paymentMethodMapper.toResponseList(List.of(paymentMethod))).thenReturn(List.of(response));

        List<PaymentMethodResponse> result = paymentMethodService.getActivePaymentMethods("param-company");

        assertEquals(List.of(response), result);
        verify(paymentMethodRepository).findActiveNotDeletedByCompany(CompanyOid.of("resolved-company"));
        verify(paymentMethodRepository, never()).findAllNotDeletedByCompany(any());
        verify(modulePermissionChecker, never()).requirePermission(any(), any());
    }

    @Test
    void createPaymentMethodRequiresTheCreatePermission() {
        doThrow(new AccessDeniedException(AuthConstants.ACCESS_DENIED))
                .when(modulePermissionChecker)
                .requirePermission(ModuleConstants.PAYMENT_METHODS_LINK, ModulePermissionAction.CREATE);

        assertThrows(AccessDeniedException.class,
                () -> paymentMethodService.createPaymentMethod(createRequest()));
        verify(paymentMethodValidator, never()).validateCreateRequest(any());
    }

    @Test
    void getPaymentMethodsPropagatesAnUnresolvableCompany() {
        when(companyService.resolveReadCompanyOid(any()))
                .thenThrow(new ResourceNotFoundException(AuthConstants.COMPANY_CONTEXT_REQUIRED));

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> paymentMethodService.getPaymentMethods("anything")
        );

        assertEquals(AuthConstants.COMPANY_CONTEXT_REQUIRED, exception.getMessage());
        verify(paymentMethodRepository, never()).findAllNotDeletedByCompany(any());
    }

    @Test
    void createPaymentMethodChecksUniquenessAndSavesTheMappedPaymentMethod() {
        CreatePaymentMethodRequest request = createRequest();
        PaymentMethod entity = paymentMethod();
        PaymentMethod saved = paymentMethod();
        PaymentMethodResponse response = response();
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(paymentMethodRepository.findNotDeletedByCompanyAndName(CompanyOid.of("company-1"), "Cash"))
                .thenReturn(Optional.empty());
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("user-1");
        when(paymentMethodMapper.toEntity(request, "company-1", "user-1")).thenReturn(entity);
        when(paymentMethodRepository.save(entity)).thenReturn(saved);
        when(paymentMethodMapper.toResponse(saved)).thenReturn(response);

        PaymentMethodResponse result = paymentMethodService.createPaymentMethod(request);

        assertEquals(response, result);
        verify(paymentMethodRepository).findNotDeletedByCompanyAndName(CompanyOid.of("company-1"), "Cash");
        verify(paymentMethodRepository).save(entity);
    }

    @Test
    void createPaymentMethodWithIsDefaultTrueClearsOtherDefaultsOfTheSameCompany() {
        CreatePaymentMethodRequest request = createRequest();
        request.setIsDefault(true);
        PaymentMethod entity = paymentMethod(null, true);
        PaymentMethod saved = paymentMethod("pm-2", true);
        PaymentMethodResponse response = response();
        PaymentMethod otherDefault = paymentMethod("pm-1", true);
        PaymentMethod otherNonDefault = paymentMethod("pm-3", false);
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(paymentMethodRepository.findNotDeletedByCompanyAndName(CompanyOid.of("company-1"), "Cash"))
                .thenReturn(Optional.empty());
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("user-1");
        when(paymentMethodMapper.toEntity(request, "company-1", "user-1")).thenReturn(entity);
        when(paymentMethodRepository.save(entity)).thenReturn(saved);
        when(paymentMethodRepository.findAllNotDeletedByCompany(CompanyOid.of("company-1")))
                .thenReturn(List.of(saved, otherDefault, otherNonDefault));
        when(paymentMethodMapper.toResponse(saved)).thenReturn(response);

        PaymentMethodResponse result = paymentMethodService.createPaymentMethod(request);

        assertEquals(response, result);
        verify(paymentMethodRepository).save(entity);
        verify(paymentMethodRepository, never()).save(otherDefault);
        verify(paymentMethodRepository, never()).save(otherNonDefault);
        org.mockito.ArgumentCaptor<PaymentMethod> captor = org.mockito.ArgumentCaptor.forClass(PaymentMethod.class);
        verify(paymentMethodRepository, org.mockito.Mockito.times(2)).save(captor.capture());
        PaymentMethod cleared = captor.getAllValues().get(1);
        assertEquals("pm-1", cleared.getId());
        assertFalse(cleared.getIsDefault());
        assertTrue(cleared.getUpdatedDate().isAfter(otherDefault.getUpdatedDate()));
    }

    @Test
    void createPaymentMethodWithIsDefaultFalseDoesNotClearOtherDefaults() {
        CreatePaymentMethodRequest request = createRequest();
        request.setIsDefault(false);
        PaymentMethod entity = paymentMethod(null, false);
        PaymentMethod saved = paymentMethod("pm-2", false);
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(paymentMethodRepository.findNotDeletedByCompanyAndName(CompanyOid.of("company-1"), "Cash"))
                .thenReturn(Optional.empty());
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("user-1");
        when(paymentMethodMapper.toEntity(request, "company-1", "user-1")).thenReturn(entity);
        when(paymentMethodRepository.save(entity)).thenReturn(saved);
        when(paymentMethodMapper.toResponse(saved)).thenReturn(response());

        paymentMethodService.createPaymentMethod(request);

        verify(paymentMethodRepository, never()).findAllNotDeletedByCompany(any());
        verify(paymentMethodRepository, org.mockito.Mockito.times(1)).save(any());
    }

    @Test
    void createPaymentMethodRejectsAnExistingNameWithoutSaving() {
        CreatePaymentMethodRequest request = createRequest();
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(paymentMethodRepository.findNotDeletedByCompanyAndName(CompanyOid.of("company-1"), "Cash"))
                .thenReturn(Optional.of(paymentMethod()));

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> paymentMethodService.createPaymentMethod(request)
        );

        assertEquals(List.of(PaymentMethodConstants.NAME_ALREADY_EXISTS_ERROR), exception.getDetails());
        verify(paymentMethodMapper, never()).toEntity(any(), any(), any());
        verify(paymentMethodRepository, never()).save(any());
    }

    @Test
    void createPaymentMethodFormatsAPersistenceFailure() {
        CreatePaymentMethodRequest request = createRequest();
        PaymentMethod entity = paymentMethod();
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(paymentMethodRepository.findNotDeletedByCompanyAndName(CompanyOid.of("company-1"), "Cash"))
                .thenReturn(Optional.empty());
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("user-1");
        when(paymentMethodMapper.toEntity(request, "company-1", "user-1")).thenReturn(entity);
        when(paymentMethodRepository.save(entity)).thenThrow(new RuntimeException("database down"));

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> paymentMethodService.createPaymentMethod(request)
        );

        assertEquals(List.of(PaymentMethodConstants.CREATE_ERROR), exception.getDetails());
    }

    @Test
    void updatePaymentMethodUsesTheValidatedObjectAppliesChangesAndSaves() {
        UpdatePaymentMethodRequest request = new UpdatePaymentMethodRequest();
        request.setName("Card");
        PaymentMethod existing = paymentMethod();
        PaymentMethod updated = paymentMethod();
        PaymentMethodResponse response = response();
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(paymentMethodValidator.requireExisting(CompanyOid.of("company-1"), "pm-1")).thenReturn(existing);
        when(paymentMethodMapper.applyUpdate(existing, request, "company-1")).thenReturn(updated);
        when(paymentMethodRepository.save(updated)).thenReturn(updated);
        when(paymentMethodMapper.toResponse(updated)).thenReturn(response);

        PaymentMethodResponse result = paymentMethodService.updatePaymentMethod("pm-1", "company-1", request);

        assertEquals(response, result);
        verify(paymentMethodValidator).requireExisting(CompanyOid.of("company-1"), "pm-1");
        verify(paymentMethodMapper).applyUpdate(existing, request, "company-1");
        verify(paymentMethodRepository).save(updated);
    }

    @Test
    void updatePaymentMethodAllowsChangingTheCompanyForAnUnscopedSession() {
        UpdatePaymentMethodRequest request = new UpdatePaymentMethodRequest();
        request.setCompanyOid("company-2");
        PaymentMethod existing = paymentMethod();
        PaymentMethod updated = paymentMethod();
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(companyService.resolveRequiredCompanyOid("company-2")).thenReturn(CompanyOid.of("company-2"));
        when(paymentMethodValidator.requireExisting(CompanyOid.of("company-1"), "pm-1")).thenReturn(existing);
        when(paymentMethodMapper.applyUpdate(existing, request, "company-2")).thenReturn(updated);
        when(paymentMethodRepository.save(updated)).thenReturn(updated);
        when(paymentMethodMapper.toResponse(updated)).thenReturn(response());

        paymentMethodService.updatePaymentMethod("pm-1", "company-1", request);

        verify(paymentMethodMapper).applyUpdate(existing, request, "company-2");
    }

    @Test
    void updatePaymentMethodWithIsDefaultTrueClearsOtherDefaultsOfTheEffectiveCompany() {
        UpdatePaymentMethodRequest request = new UpdatePaymentMethodRequest();
        request.setIsDefault(true);
        request.setCompanyOid("company-2");
        PaymentMethod existing = paymentMethod("pm-1", false);
        PaymentMethod updated = paymentMethod("pm-1", true);
        PaymentMethodResponse response = response();
        PaymentMethod otherDefault = paymentMethod("pm-2", true);
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(companyService.resolveRequiredCompanyOid("company-2")).thenReturn(CompanyOid.of("company-2"));
        when(paymentMethodValidator.requireExisting(CompanyOid.of("company-1"), "pm-1")).thenReturn(existing);
        when(paymentMethodMapper.applyUpdate(existing, request, "company-2")).thenReturn(updated);
        when(paymentMethodRepository.save(updated)).thenReturn(updated);
        when(paymentMethodRepository.findAllNotDeletedByCompany(CompanyOid.of("company-2")))
                .thenReturn(List.of(updated, otherDefault));
        when(paymentMethodMapper.toResponse(updated)).thenReturn(response);

        PaymentMethodResponse result = paymentMethodService.updatePaymentMethod("pm-1", "company-1", request);

        assertEquals(response, result);
        org.mockito.ArgumentCaptor<PaymentMethod> captor = org.mockito.ArgumentCaptor.forClass(PaymentMethod.class);
        verify(paymentMethodRepository, org.mockito.Mockito.times(2)).save(captor.capture());
        PaymentMethod cleared = captor.getAllValues().get(1);
        assertEquals("pm-2", cleared.getId());
        assertFalse(cleared.getIsDefault());
        assertTrue(cleared.getUpdatedDate().isAfter(otherDefault.getUpdatedDate()));
    }

    @Test
    void updatePaymentMethodWithNullIsDefaultKeepsThePreviousValueAndDoesNotClearOthers() {
        UpdatePaymentMethodRequest request = new UpdatePaymentMethodRequest();
        request.setName("Card");
        PaymentMethod existing = paymentMethod("pm-1", true);
        PaymentMethod updated = paymentMethod("pm-1", true);
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(paymentMethodValidator.requireExisting(CompanyOid.of("company-1"), "pm-1")).thenReturn(existing);
        when(paymentMethodMapper.applyUpdate(existing, request, "company-1")).thenReturn(updated);
        when(paymentMethodRepository.save(updated)).thenReturn(updated);
        when(paymentMethodMapper.toResponse(updated)).thenReturn(response());

        paymentMethodService.updatePaymentMethod("pm-1", "company-1", request);

        verify(paymentMethodMapper).applyUpdate(existing, request, "company-1");
        verify(paymentMethodRepository, org.mockito.Mockito.times(1)).save(any());
    }

    @Test
    void updatePaymentMethodRejectsAMissingPaymentMethodWithoutSaving() {
        UpdatePaymentMethodRequest request = new UpdatePaymentMethodRequest();
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(paymentMethodValidator.requireExisting(CompanyOid.of("company-1"), "pm-9"))
                .thenThrow(new InvalidRequestException(
                        com.contatodo.shared.constants.ResponseConstants.VALIDATION_ERROR_MESSAGE,
                        List.of(PaymentMethodConstants.NOT_FOUND_ERROR)
                ));

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> paymentMethodService.updatePaymentMethod("pm-9", "company-1", request)
        );

        assertEquals(List.of(PaymentMethodConstants.NOT_FOUND_ERROR), exception.getDetails());
        verify(paymentMethodRepository, never()).save(any());
    }

    @Test
    void updatePaymentMethodFormatsAPersistenceFailure() {
        UpdatePaymentMethodRequest request = new UpdatePaymentMethodRequest();
        PaymentMethod existing = paymentMethod();
        PaymentMethod updated = paymentMethod();
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(paymentMethodValidator.requireExisting(CompanyOid.of("company-1"), "pm-1")).thenReturn(existing);
        when(paymentMethodMapper.applyUpdate(existing, request, "company-1")).thenReturn(updated);
        when(paymentMethodRepository.save(updated)).thenThrow(new RuntimeException("database down"));

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> paymentMethodService.updatePaymentMethod("pm-1", "company-1", request)
        );

        assertEquals(List.of(PaymentMethodConstants.UPDATE_ERROR), exception.getDetails());
    }

    @Test
    void deletePaymentMethodMarksTheValidatedObjectAsDeleted() {
        PaymentMethod existing = paymentMethod();
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(paymentMethodValidator.requireExisting(CompanyOid.of("company-1"), "pm-1")).thenReturn(existing);

        paymentMethodService.deletePaymentMethod("pm-1", "company-1");

        ArgumentCaptor<PaymentMethod> captor = ArgumentCaptor.forClass(PaymentMethod.class);
        verify(paymentMethodRepository).save(captor.capture());
        PaymentMethod saved = captor.getValue();
        assertEquals("pm-1", saved.getId());
        assertTrue(saved.getIsDelete());
        assertFalse(saved.getIsActive());
        assertTrue(saved.getUpdatedDate().isAfter(existing.getUpdatedDate()));
    }

    @Test
    void deletePaymentMethodRejectsTheDefaultMethodWithoutSaving() {
        PaymentMethod existing = paymentMethod("pm-1", true);
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(paymentMethodValidator.requireExisting(CompanyOid.of("company-1"), "pm-1")).thenReturn(existing);

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> paymentMethodService.deletePaymentMethod("pm-1", "company-1")
        );

        assertEquals("PAYMENT_METHOD_DEFAULT_CANNOT_BE_DELETED", exception.getMessage());
        assertEquals(List.of(PaymentMethodConstants.DEFAULT_CANNOT_BE_DELETED_ERROR), exception.getDetails());
        verify(paymentMethodRepository, never()).save(any());
    }

    @Test
    void deletePaymentMethodRejectsAMissingPaymentMethodWithoutSaving() {
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(paymentMethodValidator.requireExisting(CompanyOid.of("company-1"), "pm-9"))
                .thenThrow(new InvalidRequestException(
                        com.contatodo.shared.constants.ResponseConstants.VALIDATION_ERROR_MESSAGE,
                        List.of(PaymentMethodConstants.NOT_FOUND_ERROR)
                ));

        assertThrows(
                InvalidRequestException.class,
                () -> paymentMethodService.deletePaymentMethod("pm-9", "company-1")
        );
        verify(paymentMethodRepository, never()).save(any());
    }

    @Test
    void deletePaymentMethodFormatsAPersistenceFailure() {
        PaymentMethod existing = paymentMethod();
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(paymentMethodValidator.requireExisting(CompanyOid.of("company-1"), "pm-1")).thenReturn(existing);
        when(paymentMethodRepository.save(any(PaymentMethod.class))).thenThrow(new RuntimeException("database down"));

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> paymentMethodService.deletePaymentMethod("pm-1", "company-1")
        );

        assertEquals(List.of(PaymentMethodConstants.DELETE_ERROR), exception.getDetails());
    }

    private CreatePaymentMethodRequest createRequest() {
        CreatePaymentMethodRequest request = new CreatePaymentMethodRequest();
        request.setName("Cash");
        request.setDescription("Cash payment");
        request.setCompanyOid("company-1");
        return request;
    }

    private PaymentMethod paymentMethod() {
        return paymentMethod("pm-1", false);
    }

    private PaymentMethod paymentMethod(String id, boolean isDefault) {
        LocalDateTime createdDate = LocalDateTime.of(2024, 1, 1, 10, 0);
        return PaymentMethod.builder()
                .id(id)
                .name("Cash")
                .description("Cash payment")
                .companyOid("company-1")
                .createdDate(createdDate)
                .updatedDate(createdDate)
                .byUserOid("user-1")
                .isDelete(false)
                .isActive(true)
                .isDefault(isDefault)
                .build();
    }

    private PaymentMethodResponse response() {
        PaymentMethodResponse response = new PaymentMethodResponse();
        response.setId("pm-1");
        response.setName("Cash");
        response.setDescription("Cash payment");
        response.setCompanyOid("company-1");
        response.setByUserOid("user-1");
        response.setIsDeleted(false);
        response.setIsActive(true);
        response.setIsDefault(false);
        return response;
    }
}
