package com.contatodo.application.services;

import com.contatodo.application.dto.request.CreateRoleRequest;
import com.contatodo.application.dto.request.UpdateRoleRequest;
import com.contatodo.application.dto.response.RoleResponse;
import com.contatodo.application.mapper.RoleMapper;
import com.contatodo.domain.entities.Role;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.model.ModulePermissionAction;
import com.contatodo.domain.repositories.RoleRepository;
import com.contatodo.shared.constants.ModuleConstants;
import com.contatodo.shared.constants.RoleConstants;
import com.contatodo.shared.exceptions.InvalidRequestException;
import com.contatodo.application.port.AuthenticatedUserProvider;
import com.contatodo.application.port.CompanyContextProvider;
import com.contatodo.application.port.ModulePermissionChecker;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Service containing role business logic.
 */
@Service
public class RoleService {

    private final RoleRepository roleRepository;
    private final RoleMapper roleMapper;
    private final AuthenticatedUserProvider authenticatedUserProvider;
    private final CompanyService companyService;
    private final CompanyContextProvider companyContextProvider;
    private final ModulePermissionChecker modulePermissionChecker;

    /**
     * Creates a role service.
     *
     * @param roleRepository Role repository port.
     * @param roleMapper Role mapper.
     * @param authenticatedUserProvider Authenticated user provider.
     * @param companyService Company service used to resolve the owning company.
     * @param companyContextProvider Company context provider.
     * @param modulePermissionChecker Module permission checker.
     */
    public RoleService(
            RoleRepository roleRepository,
            RoleMapper roleMapper,
            AuthenticatedUserProvider authenticatedUserProvider,
            CompanyService companyService,
            CompanyContextProvider companyContextProvider,
            ModulePermissionChecker modulePermissionChecker
    ) {
        this.roleRepository = roleRepository;
        this.roleMapper = roleMapper;
        this.authenticatedUserProvider = authenticatedUserProvider;
        this.companyService = companyService;
        this.companyContextProvider = companyContextProvider;
        this.modulePermissionChecker = modulePermissionChecker;
    }

    /**
     * Creates a new role owned by the resolved company.
     *
     * @param request Create role request.
     * @return Created role response.
     */
    public RoleResponse createRole(CreateRoleRequest request) {
        modulePermissionChecker.requirePermission(ModuleConstants.ROLES_LINK, ModulePermissionAction.CREATE);
        CompanyOid companyOid = companyService.resolveRequiredCompanyOid(request.getCompanyOid());
        String userOid = authenticatedUserProvider.getCurrentUserOid();

        Role role = roleMapper.toEntity(request, userOid, companyOid);
        Role savedRole = roleRepository.save(role);
        return roleMapper.toResponse(savedRole);
    }

    /**
     * Retrieves all non-deleted roles visible to the resolved company, including
     * shared legacy roles.
     *
     * @param requestedCompanyOid Company identifier supplied in the request.
     * @return List of role responses.
     */
    public List<RoleResponse> getRoles(String requestedCompanyOid) {
        modulePermissionChecker.requirePermission(ModuleConstants.ROLES_LINK, ModulePermissionAction.VIEW);
        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        List<Role> roles = roleRepository.findAllNotDeletedByCompanyOrGlobal(companyOid);
        return roleMapper.toResponseList(roles);
    }

    /**
     * Updates an existing role. The resolved company must own the role or the
     * role must be a shared legacy one, which the update claims for that
     * company.
     *
     * @param id Role ID.
     * @param request Update role request.
     */
    public void updateRole(String id, UpdateRoleRequest request) {
        modulePermissionChecker.requirePermission(ModuleConstants.ROLES_LINK, ModulePermissionAction.UPDATE);
        CompanyOid companyOid = companyService.resolveRequiredCompanyOid(request.getCompanyOid());
        Optional<Role> roleOptional = roleRepository.findByIdAndCompanyOrGlobal(id, companyOid);
        if (roleOptional.isEmpty()) {
            throw new InvalidRequestException(RoleConstants.ROLE_NOT_FOUND, List.of(RoleConstants.ROLE_NOT_FOUND));
        }

        Role role = roleOptional.get();

        if (role.getIsDeleted()) {
            throw new InvalidRequestException(RoleConstants.ROLE_UPDATE_DELETED_ERROR, List.of(RoleConstants.ROLE_UPDATE_DELETED_ERROR));
        }

        roleRepository.save(
                roleMapper.updateEntity(role, request, authenticatedUserProvider.getCurrentUserOid(), companyOid)
        );
    }

    /**
     * Logically deletes a role. Company users can only delete roles owned by
     * their company; shared legacy roles require root.
     *
     * @param id Role ID.
     * @param requestedCompanyOid Company identifier supplied in the request.
     */
    public void deleteRole(String id, String requestedCompanyOid) {
        modulePermissionChecker.requirePermission(ModuleConstants.ROLES_LINK, ModulePermissionAction.DELETE);
        Role role = findDeletableRole(id, requestedCompanyOid);

        if (role.getIsDeleted()) {
            throw new InvalidRequestException(RoleConstants.ROLE_ALREADY_DELETED_ERROR, List.of(RoleConstants.ROLE_ALREADY_DELETED_ERROR));
        }

        roleRepository.save(role.markDeleted());
    }

    /**
     * Resolves the role the current actor is allowed to delete.
     *
     * @param id Role ID.
     * @param requestedCompanyOid Company identifier supplied in the request.
     * @return Deletable role entity.
     */
    private Role findDeletableRole(String id, String requestedCompanyOid) {
        if (companyContextProvider.isRoot()) {
            return roleRepository.findById(id)
                    .orElseThrow(() -> new InvalidRequestException(RoleConstants.ROLE_NOT_FOUND, List.of(RoleConstants.ROLE_NOT_FOUND)));
        }
        CompanyOid companyOid = companyService.resolveRequiredCompanyOid(requestedCompanyOid);
        return roleRepository.findByIdAndCompanyOrGlobal(id, companyOid)
                .filter(role -> role.getCompanyOid() != null && role.getCompanyOid().equals(companyOid))
                .orElseThrow(() -> new InvalidRequestException(RoleConstants.ROLE_NOT_FOUND, List.of(RoleConstants.ROLE_NOT_FOUND)));
    }

}
