package com.contatodo.adapters.inbound.web;

import com.contatodo.application.dto.request.CreateProductTransferRequest;
import com.contatodo.application.dto.request.UpdateProductTransferRequest;
import com.contatodo.application.dto.response.CursorPageResponse;
import com.contatodo.application.dto.response.ProductTransferResponse;
import com.contatodo.application.services.ProductTransferService;
import com.contatodo.shared.constants.CursorConstants;
import com.contatodo.shared.constants.ProductTransferConstants;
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

import java.time.LocalDate;
import java.util.List;

/**
 * REST controller for product transfer endpoints.
 */
@RestController
@RequestMapping("/product-transfer")
public class ProductTransferController {

    private final ProductTransferService productTransferService;

    /**
     * Creates a product transfer controller.
     *
     * @param productTransferService Product transfer service.
     */
    public ProductTransferController(ProductTransferService productTransferService) {
        this.productTransferService = productTransferService;
    }

    /**
     * Creates a new product transfer between branches.
     *
     * @param request Create product transfer request.
     * @return Created product transfer response.
     */
    @PostMapping
    public ResponseEntity<ApiResponse<ProductTransferResponse>> createTransfer(
            @RequestBody CreateProductTransferRequest request) {
        ProductTransferResponse transfer = productTransferService.createTransfer(request);
        return WebResponses.ok(ProductTransferConstants.TRANSFER_CREATED, transfer);
    }

    /**
     * Retrieves one cursor page of non-deleted product transfers.
     *
     * <p>The owning company comes from the session token; a session without a
     * company, such as root, must supply the {@code companyOid} parameter.
     * Navigation is keyset based: send back the {@code nextCursor} or
     * {@code previousCursor} of a response.</p>
     *
     * @param startDate First day of the creation date range, inclusive. Defaults to today.
     * @param endDate Last day of the creation date range, inclusive. Defaults to today.
     * @param companyOid Owning company, used when the session has no company claim.
     * @param sortBy Sort field: {@code date}.
     * @param sortDirection Sort direction: {@code asc} or {@code desc}.
     * @param cursor Opaque boundary cursor, absent for the first page.
     * @param direction Navigation direction: {@code next} or {@code previous}.
     * @param size Page size.
     * @return Cursor page of product transfers.
     */
    @GetMapping("/page")
    public ResponseEntity<ApiResponse<CursorPageResponse<ProductTransferResponse>>> getTransfersPage(
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate,
            @RequestParam(required = false) String companyOid,
            @RequestParam(defaultValue = ProductTransferConstants.TRANSFER_SORT_DATE) String sortBy,
            @RequestParam(defaultValue = ProductTransferConstants.TRANSFER_SORT_DIRECTION_DESC) String sortDirection,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = CursorConstants.DIRECTION_NEXT) String direction,
            @RequestParam(defaultValue = ProductTransferConstants.TRANSFER_PAGE_DEFAULT_SIZE) int size) {
        CursorPageResponse<ProductTransferResponse> transfers = productTransferService.getTransfersPage(
                startDate, endDate, companyOid, sortBy, sortDirection, cursor, direction, size);
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, transfers);
    }

    /**
     * Retrieves a non-deleted product transfer by identifier.
     *
     * @param productTransferOid Transfer identifier.
     * @param companyOid Owning company, used when the session has no company claim.
     * @return Product transfer response.
     */
    @GetMapping("/{productTransferOid}")
    public ResponseEntity<ApiResponse<ProductTransferResponse>> getTransfer(
            @PathVariable String productTransferOid,
            @RequestParam(required = false) String companyOid) {
        ProductTransferResponse transfer = productTransferService.getTransferById(productTransferOid, companyOid);
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, transfer);
    }

    /**
     * Replaces the product lines of an existing transfer.
     *
     * @param productTransferOid Transfer identifier.
     * @param companyOid Owning company, used when the session has no company claim.
     * @param request Update product transfer request.
     * @return Updated product transfer response.
     */
    @PutMapping("/{productTransferOid}")
    public ResponseEntity<ApiResponse<ProductTransferResponse>> updateTransfer(
            @PathVariable String productTransferOid,
            @RequestParam(required = false) String companyOid,
            @RequestBody UpdateProductTransferRequest request) {
        ProductTransferResponse transfer = productTransferService.updateTransfer(
                productTransferOid, companyOid, request);
        return WebResponses.ok(ProductTransferConstants.TRANSFER_UPDATED, transfer);
    }

    /**
     * Logically deletes a product transfer and reverts its stock movements.
     *
     * @param productTransferOid Transfer identifier.
     * @param companyOid Owning company, used when the session has no company claim.
     * @return Success response without the deleted transfer data.
     */
    @DeleteMapping("/{productTransferOid}")
    public ResponseEntity<ApiResponse<List<Object>>> deleteTransfer(
            @PathVariable String productTransferOid,
            @RequestParam(required = false) String companyOid) {
        productTransferService.deleteTransfer(productTransferOid, companyOid);
        return WebResponses.okNoData(ProductTransferConstants.TRANSFER_DELETED);
    }
}
