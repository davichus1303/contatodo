package com.contatodo.application.services;

import com.contatodo.application.dto.request.CreateAcquisitionTypeRequest;
import com.contatodo.application.dto.request.UpdateAcquisitionTypeRequest;
import com.contatodo.application.dto.response.AcquisitionTypeResponse;
import com.contatodo.application.mapper.AcquisitionTypeMapper;
import com.contatodo.application.port.AuthenticatedUserProvider;
import com.contatodo.application.port.CompanyContextProvider;
import com.contatodo.application.port.ModulePermissionChecker;
import com.contatodo.application.validators.AcquisitionTypeValidator;
import com.contatodo.domain.entities.AcquisitionType;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.repositories.AcquisitionTypeRepository;
import com.contatodo.shared.constants.AcquisitionTypeConstants;
import com.contatodo.shared.exceptions.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link AcquisitionTypeService} company scoping, delete and
 * update rules.
 */
@ExtendWith(MockitoExtension.class)
class AcquisitionTypeServiceTest {

    private static final CompanyOid COMPANY = CompanyOid.of("company-1");
    private static final CompanyOid OTHER_COMPANY = CompanyOid.of("company-2");

    @Mock
    private AcquisitionTypeRepository acquisitionTypeRepository;

    @Mock
    private AcquisitionTypeValidator acquisitionTypeValidator;

    @Mock
    private AcquisitionTypeMapper acquisitionTypeMapper;

    @Mock
    private AuthenticatedUserProvider authenticatedUserProvider;

    @Mock
    private CompanyService companyService;

    @Mock
    private CompanyContextProvider companyContextProvider;

    @Mock
    private ModulePermissionChecker modulePermissionChecker;

    private AcquisitionTypeService service;

    @BeforeEach
    void setUp() {
        service = new AcquisitionTypeService(
                acquisitionTypeRepository, acquisitionTypeValidator,
                acquisitionTypeMapper, authenticatedUserProvider,
                companyService, companyContextProvider, modulePermissionChecker
        );
    }

    private AcquisitionType activeType() {
        return activeType(COMPANY);
    }

    private AcquisitionType activeType(CompanyOid companyOid) {
        return AcquisitionType.builder()
                .id("t-1")
                .name("Compra")
                .byUserOid("user-1")
                .isActive(true)
                .isDeleted(false)
                .affectsInventory(true)
                .companyOid(companyOid)
                .build();
    }

    @Test
    void createAcquisitionTypeStampsResolvedCompany() {
        CreateAcquisitionTypeRequest request = new CreateAcquisitionTypeRequest();
        request.setName("Compra");
        when(companyService.resolveRequiredCompanyOid(null)).thenReturn(COMPANY);
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("user-1");
        when(acquisitionTypeMapper.toEntity(request, "user-1", COMPANY)).thenReturn(activeType());
        when(acquisitionTypeRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(acquisitionTypeMapper.toResponse(any())).thenReturn(new AcquisitionTypeResponse());

        service.createAcquisitionType(request);

        verify(acquisitionTypeValidator).validateCreateRequest(request, COMPANY);
        verify(acquisitionTypeRepository).save(any());
    }

    @Test
    void getActiveAcquisitionTypesScopesByResolvedCompany() {
        when(companyService.resolveReadCompanyOid("company-1")).thenReturn(COMPANY);
        when(acquisitionTypeRepository.findActiveAndNotDeletedByCompany(COMPANY))
                .thenReturn(java.util.List.of());

        service.getActiveAcquisitionTypes("company-1");

        verify(acquisitionTypeRepository).findActiveAndNotDeletedByCompany(COMPANY);
    }

    @Test
    void updateAcquisitionTypeSetsUpdatedByUserOidAndKeepsCreator() {
        service = new AcquisitionTypeService(
                acquisitionTypeRepository, acquisitionTypeValidator,
                new AcquisitionTypeMapper(), authenticatedUserProvider,
                companyService, companyContextProvider, modulePermissionChecker
        );

        UpdateAcquisitionTypeRequest request = new UpdateAcquisitionTypeRequest();
        request.setName("Adquisición");

        when(companyService.resolveRequiredCompanyOid(null)).thenReturn(COMPANY);
        when(acquisitionTypeRepository.findByIdAndCompanyOrGlobal("t-1", COMPANY))
                .thenReturn(Optional.of(activeType()));
        when(acquisitionTypeRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("editor-t");

        service.updateAcquisitionType("t-1", request);

        ArgumentCaptor<AcquisitionType> captor = ArgumentCaptor.forClass(AcquisitionType.class);
        verify(acquisitionTypeRepository).save(captor.capture());
        AcquisitionType saved = captor.getValue();
        assertEquals("user-1", saved.getByUserOid());
        assertEquals("editor-t", saved.getUpdatedByUserOid());
        assertEquals("Adquisición", saved.getName());
        assertEquals(COMPANY, saved.getCompanyOid());
    }

    @Test
    void updateClaimsSharedLegacyTypeForTheCompany() {
        service = new AcquisitionTypeService(
                acquisitionTypeRepository, acquisitionTypeValidator,
                new AcquisitionTypeMapper(), authenticatedUserProvider,
                companyService, companyContextProvider, modulePermissionChecker
        );

        UpdateAcquisitionTypeRequest request = new UpdateAcquisitionTypeRequest();
        request.setName("Adquisición");

        when(companyService.resolveRequiredCompanyOid(null)).thenReturn(COMPANY);
        when(acquisitionTypeRepository.findByIdAndCompanyOrGlobal("t-1", COMPANY))
                .thenReturn(Optional.of(activeType(null)));
        when(acquisitionTypeRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("editor-t");

        service.updateAcquisitionType("t-1", request);

        ArgumentCaptor<AcquisitionType> captor = ArgumentCaptor.forClass(AcquisitionType.class);
        verify(acquisitionTypeRepository).save(captor.capture());
        assertEquals(COMPANY, captor.getValue().getCompanyOid());
    }

    @Test
    void updateHidesTypeOutsideCompanyScopeFromValidator() {
        UpdateAcquisitionTypeRequest request = new UpdateAcquisitionTypeRequest();
        when(companyService.resolveRequiredCompanyOid(null)).thenReturn(COMPANY);
        when(acquisitionTypeRepository.findByIdAndCompanyOrGlobal("t-1", COMPANY))
                .thenReturn(Optional.empty());

        service.updateAcquisitionType("t-1", request);

        verify(acquisitionTypeValidator).validateUpdateRequest(request, null, COMPANY);
    }

    @Test
    void deleteByRootUsesUnscopedLookup() {
        when(companyContextProvider.isRoot()).thenReturn(true);
        when(acquisitionTypeRepository.findById("t-1")).thenReturn(Optional.of(activeType()));
        when(acquisitionTypeRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(acquisitionTypeMapper.toResponse(any())).thenReturn(new AcquisitionTypeResponse());

        service.deleteAcquisitionType("t-1", null);

        verify(acquisitionTypeRepository).findById("t-1");
        verify(acquisitionTypeRepository).save(any());
    }

    @Test
    void deleteByCompanyUserDeletesOwnedType() {
        when(companyContextProvider.isRoot()).thenReturn(false);
        when(companyService.resolveRequiredCompanyOid(null)).thenReturn(COMPANY);
        when(acquisitionTypeRepository.findByIdAndCompanyOrGlobal("t-1", COMPANY))
                .thenReturn(Optional.of(activeType(COMPANY)));
        when(acquisitionTypeRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(acquisitionTypeMapper.toResponse(any())).thenReturn(new AcquisitionTypeResponse());

        service.deleteAcquisitionType("t-1", null);

        verify(acquisitionTypeRepository).save(any());
    }

    @Test
    void deleteByCompanyUserRejectsSharedLegacyType() {
        when(companyContextProvider.isRoot()).thenReturn(false);
        when(companyService.resolveRequiredCompanyOid(null)).thenReturn(COMPANY);
        when(acquisitionTypeRepository.findByIdAndCompanyOrGlobal("t-1", COMPANY))
                .thenReturn(Optional.of(activeType(null)));

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> service.deleteAcquisitionType("t-1", null)
        );
        assertEquals(AcquisitionTypeConstants.NOT_FOUND_ERROR, exception.getMessage());
        verify(acquisitionTypeRepository, never()).save(any());
    }

    @Test
    void deleteByCompanyUserRejectsOtherCompanyType() {
        when(companyContextProvider.isRoot()).thenReturn(false);
        when(companyService.resolveRequiredCompanyOid(null)).thenReturn(COMPANY);
        when(acquisitionTypeRepository.findByIdAndCompanyOrGlobal("t-1", COMPANY))
                .thenReturn(Optional.of(activeType(OTHER_COMPANY)));

        assertThrows(ResourceNotFoundException.class, () -> service.deleteAcquisitionType("t-1", null));
        verify(acquisitionTypeRepository, never()).save(any());
    }

    @Test
    void deleteUnknownTypeThrowsNotFound() {
        when(companyContextProvider.isRoot()).thenReturn(true);
        when(acquisitionTypeRepository.findById("missing")).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> service.deleteAcquisitionType("missing", null)
        );
        assertEquals(AcquisitionTypeConstants.NOT_FOUND_ERROR, exception.getMessage());
        verify(acquisitionTypeRepository, never()).save(any());
    }

    @Test
    void deleteAlreadyDeletedTypeThrowsAlreadyDeleted() {
        when(companyContextProvider.isRoot()).thenReturn(true);
        when(acquisitionTypeRepository.findById("t-1"))
                .thenReturn(Optional.of(activeType().markDeleted()));

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> service.deleteAcquisitionType("t-1", null)
        );
        assertEquals(AcquisitionTypeConstants.ALREADY_DELETED_ERROR, exception.getMessage());
        verify(acquisitionTypeRepository, never()).save(any());
    }

    @Test
    void getAllNotDeletedScopesByResolvedCompany() {
        when(companyService.resolveReadCompanyOid(null)).thenReturn(COMPANY);
        when(acquisitionTypeRepository.findAllNotDeletedByCompany(COMPANY))
                .thenReturn(java.util.List.of());

        service.getAllNotDeletedAcquisitionTypes(null);

        verify(acquisitionTypeRepository).findAllNotDeletedByCompany(COMPANY);
    }
}
