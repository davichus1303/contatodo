package com.contatodo.adapters.inbound.web;

import com.contatodo.application.dto.request.CreateRoleRequest;
import com.contatodo.application.dto.request.UpdateRoleRequest;
import com.contatodo.application.dto.response.RoleResponse;
import com.contatodo.application.services.RoleService;
import com.contatodo.shared.constants.ResponseConstants;
import com.contatodo.shared.response.ApiResponse;
import com.contatodo.shared.response.WebResponses;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for role endpoints.
 */
@RestController
@RequestMapping("/roles")
public class RoleController {

    private final RoleService roleService;

    /**
     * Creates a role controller.
     *
     * @param roleService Role service.
     */
    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    /**
     * Creates a new role.
     * 
     * @param request Create role request.
     * @return Success response.
     */
    @PostMapping
    public ResponseEntity<ApiResponse<List<Object>>> createRole(@Valid @RequestBody CreateRoleRequest request) {
        roleService.createRole(request);
        return WebResponses.okNoData(ResponseConstants.CREATED_MESSAGE);
    }

    /**
     * Retrieves all non-deleted roles visible to the session company, or to the
     * requested company when the session has none.
     *
     * @param companyOid Owning company, used when the session has no company claim.
     * @return List of roles.
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<RoleResponse>>> getRoles(
            @RequestParam(required = false) String companyOid) {
        List<RoleResponse> roles = roleService.getRoles(companyOid);
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, roles);
    }

    /**
     * Updates an existing role.
     * 
     * @param id Role identifier.
     * @param request Update role request.
     * @return Success response.
     */
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<List<Object>>> updateRole(
            @PathVariable String id,
            @RequestBody UpdateRoleRequest request) {
        roleService.updateRole(id, request);
        return WebResponses.okNoData(ResponseConstants.UPDATED_MESSAGE);
    }

    /**
     * Logically deletes a role.
     * 
     * @param id Role identifier.
     * @param companyOid Owning company, used when the session has no company claim.
     * @return Success response.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<List<Object>>> deleteRole(
            @PathVariable String id,
            @RequestParam(required = false) String companyOid) {
        roleService.deleteRole(id, companyOid);
        return WebResponses.okNoData(ResponseConstants.DELETED_MESSAGE);
    }
}
