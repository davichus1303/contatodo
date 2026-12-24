package com.contatodo.application.services;

import com.contatodo.application.dto.request.CreateRoleRequest;
import com.contatodo.application.dto.request.UpdateRoleRequest;
import com.contatodo.application.dto.response.RoleResponse;
import com.contatodo.application.mapper.RoleMapper;
import com.contatodo.application.port.AuthenticatedUserProvider;
import com.contatodo.application.port.CompanyContextProvider;
import com.contatodo.application.port.ModulePermissionChecker;
import com.contatodo.domain.entities.Role;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.repositories.RoleRepository;
import com.contatodo.shared.exceptions.InvalidRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link RoleService} company scoping and audit attribution.
 */
@ExtendWith(MockitoExtension.class)
class RoleServiceTest {

    private static final CompanyOid COMPANY = CompanyOid.of("company-1");

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private RoleMapper roleMapper;

    @Mock
    private AuthenticatedUserProvider authenticatedUserProvider;

    @Mock
    private CompanyService companyService;

    @Mock
    private CompanyContextProvider companyContextProvider;

    @Mock
    private ModulePermissionChecker modulePermissionChecker;

    private RoleService roleService;

    @BeforeEach
    void setUp() {
        roleService = new RoleService(
                roleRepository, roleMapper, authenticatedUserProvider,
                companyService, companyContextProvider, modulePermissionChecker
        );
    }

    private Role existingRole() {
        return existingRole(COMPANY);
    }

    private Role existingRole(CompanyOid companyOid) {
        return Role.builder()
                .id("role-1")
                .name("Administrator")
                .byUserOid("creator-1")
                .isActive(true)
                .isDeleted(false)
                .companyOid(companyOid)
                .build();
    }

    @Test
    void createRoleAssignsTheAuthenticatedUserAsCreator() {
        CreateRoleRequest request = new CreateRoleRequest();
        request.setName("Administrator");
        when(companyService.resolveRequiredCompanyOid(null)).thenReturn(COMPANY);
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("creator-1");
        when(roleMapper.toEntity(request, "creator-1", COMPANY)).thenReturn(existingRole());
        when(roleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(roleMapper.toResponse(any())).thenReturn(new RoleResponse());

        roleService.createRole(request);

        verify(roleMapper).toEntity(request, "creator-1", COMPANY);
    }

    @Test
    void getRolesScopesByResolvedCompany() {
        when(companyService.resolveReadCompanyOid("company-1")).thenReturn(COMPANY);
        when(roleRepository.findAllNotDeletedByCompanyOrGlobal(COMPANY)).thenReturn(java.util.List.of());

        roleService.getRoles("company-1");

        verify(roleRepository).findAllNotDeletedByCompanyOrGlobal(COMPANY);
    }

    @Test
    void updateRolePassesTheAuthenticatedUserAsEditor() {
        when(companyService.resolveRequiredCompanyOid(null)).thenReturn(COMPANY);
        when(roleRepository.findByIdAndCompanyOrGlobal("role-1", COMPANY))
                .thenReturn(Optional.of(existingRole()));
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("editor-1");
        when(roleMapper.updateEntity(any(), any(), eq("editor-1"), eq(COMPANY))).thenReturn(existingRole());
        when(roleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        roleService.updateRole("role-1", new UpdateRoleRequest());

        verify(roleMapper).updateEntity(any(), any(), eq("editor-1"), eq(COMPANY));
    }

    @Test
    void updateRoleClaimsSharedLegacyRoleForTheCompany() {
        when(companyService.resolveRequiredCompanyOid(null)).thenReturn(COMPANY);
        when(roleRepository.findByIdAndCompanyOrGlobal("role-1", COMPANY))
                .thenReturn(Optional.of(existingRole(null)));
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("editor-1");
        when(roleMapper.updateEntity(any(), any(), eq("editor-1"), eq(COMPANY)))
                .thenReturn(existingRole(COMPANY));
        when(roleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        roleService.updateRole("role-1", new UpdateRoleRequest());

        verify(roleRepository).findByIdAndCompanyOrGlobal("role-1", COMPANY);
        verify(roleRepository).save(any());
    }

    @Test
    void updateRoleRejectsAnUnknownRole() {
        when(companyService.resolveRequiredCompanyOid(null)).thenReturn(COMPANY);
        when(roleRepository.findByIdAndCompanyOrGlobal("role-404", COMPANY)).thenReturn(Optional.empty());

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> roleService.updateRole("role-404", new UpdateRoleRequest())
        );

        assertEquals("Role not found", exception.getMessage());
        verify(roleRepository, never()).save(any());
    }

    @Test
    void deleteByRootUsesUnscopedLookup() {
        when(companyContextProvider.isRoot()).thenReturn(true);
        when(roleRepository.findById("role-1")).thenReturn(Optional.of(existingRole()));
        when(roleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        roleService.deleteRole("role-1", null);

        verify(roleRepository).findById("role-1");
        verify(roleRepository).save(any());
    }

    @Test
    void deleteByCompanyUserDeletesOwnedRole() {
        when(companyContextProvider.isRoot()).thenReturn(false);
        when(companyService.resolveRequiredCompanyOid(null)).thenReturn(COMPANY);
        when(roleRepository.findByIdAndCompanyOrGlobal("role-1", COMPANY))
                .thenReturn(Optional.of(existingRole(COMPANY)));
        when(roleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        roleService.deleteRole("role-1", null);

        verify(roleRepository).save(any());
    }

    @Test
    void deleteByCompanyUserRejectsSharedLegacyRole() {
        when(companyContextProvider.isRoot()).thenReturn(false);
        when(companyService.resolveRequiredCompanyOid(null)).thenReturn(COMPANY);
        when(roleRepository.findByIdAndCompanyOrGlobal("role-1", COMPANY))
                .thenReturn(Optional.of(existingRole(null)));

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> roleService.deleteRole("role-1", null)
        );

        assertEquals("Role not found", exception.getMessage());
        verify(roleRepository, never()).save(any());
    }
}
