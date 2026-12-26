package com.contatodo.adapters.inbound.web;

import com.contatodo.application.dto.request.CreateBranchRequest;
import com.contatodo.application.dto.request.UpdateBranchRequest;
import com.contatodo.application.dto.response.BranchResponse;
import com.contatodo.application.services.BranchService;
import com.contatodo.shared.constants.BranchConstants;
import com.contatodo.shared.constants.ResponseConstants;
import com.contatodo.shared.response.ApiResponse;
import com.contatodo.shared.response.WebResponses;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller for branch endpoints.
 */
@RestController
@RequestMapping("/branch")
public class BranchController {

    private final BranchService branchService;

    /**
     * Creates a branch controller.
     *
     * @param branchService Branch service.
     */
    public BranchController(BranchService branchService) {
        this.branchService = branchService;
    }

    /**
     * Retrieves every non-deleted branch of the resolved company, regardless of
     * its active flag.
     *
     * @param companyOid Company identifier supplied in the request.
     * @return List of branches.
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<BranchResponse>>> getBranches(
            @RequestParam(required = false) String companyOid) {
        List<BranchResponse> branches = branchService.getBranches(companyOid);
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, branches);
    }

    /**
     * Retrieves the active, non-deleted branches of the resolved company.
     *
     * @param companyOid Company identifier supplied in the request.
     * @return List of branches eligible for selection.
     */
    @GetMapping("/active")
    public ResponseEntity<ApiResponse<List<BranchResponse>>> getActiveBranches(
            @RequestParam(required = false) String companyOid) {
        List<BranchResponse> branches = branchService.getActiveBranches(companyOid);
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, branches);
    }

    /**
     * Creates a new branch for the resolved company.
     *
     * @param request Create branch request.
     * @return Created branch.
     */
    @PostMapping
    public ResponseEntity<ApiResponse<BranchResponse>> createBranch(@RequestBody CreateBranchRequest request) {
        BranchResponse branch = branchService.createBranch(request);
        return WebResponses.ok(BranchConstants.CREATED_SUCCESS, branch);
    }

    /**
     * Updates an existing branch.
     *
     * @param branchOid Branch identifier.
     * @param companyOid Company identifier supplied in the request.
     * @param request Update branch request.
     * @return Updated branch.
     */
    @PutMapping("/{branchOid}")
    public ResponseEntity<ApiResponse<BranchResponse>> updateBranch(
            @PathVariable String branchOid,
            @RequestParam(required = false) String companyOid,
            @RequestBody UpdateBranchRequest request) {
        BranchResponse branch = branchService.updateBranch(branchOid, companyOid, request);
        return WebResponses.ok(BranchConstants.UPDATED_SUCCESS, branch);
    }

    /**
     * Logically deletes a branch.
     *
     * @param branchOid Branch identifier.
     * @param companyOid Company identifier supplied in the request.
     * @return Success response without the deleted branch data.
     */
    @DeleteMapping("/{branchOid}")
    public ResponseEntity<ApiResponse<List<Object>>> deleteBranch(
            @PathVariable String branchOid,
            @RequestParam(required = false) String companyOid) {
        branchService.deleteBranch(branchOid, companyOid);
        return WebResponses.okNoData(BranchConstants.DELETED_SUCCESS);
    }
}
