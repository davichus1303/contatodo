package com.contatodo.adapters.inbound.web;

import com.contatodo.application.dto.request.CreateSaleRequest;
import com.contatodo.application.dto.response.CursorPageResponse;
import com.contatodo.application.dto.response.SaleHistorySummaryResponse;
import com.contatodo.application.dto.response.SaleResponse;
import com.contatodo.application.services.SaleService;
import com.contatodo.shared.constants.CursorConstants;
import com.contatodo.shared.constants.ResponseConstants;
import com.contatodo.shared.constants.SaleConstants;
import com.contatodo.shared.response.ApiResponse;
import com.contatodo.shared.response.WebResponses;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * REST controller for sale endpoints.
 */
@RestController
@RequestMapping("/sales")
public class SaleController {

    private final SaleService saleService;

    /**
     * Creates a sale controller.
     *
     * @param saleService Sale service.
     */
    public SaleController(SaleService saleService) {
        this.saleService = saleService;
    }

    /**
     * Creates a new sale.
     *
     * @param request Create sale request.
     * @return Created sale response.
     */
    @PostMapping
    public ResponseEntity<ApiResponse<SaleResponse>> createSale(@RequestBody CreateSaleRequest request) {
        SaleResponse sale = saleService.createSale(request);
        return WebResponses.ok(SaleConstants.SALE_CREATED, sale);
    }

    /**
     * Retrieves today's sales.
     *
     * <p>The owning company comes from the session token; when the session has
     * none, the {@code companyOid} parameter is used instead. The branch comes
     * from {@code branchOid} when sent, otherwise from the session token, and
     * when neither exists no branch filter is applied.</p>
     *
     * @param companyOid Owning company, used when the session has no company claim.
     * @param branchOid Optional branch to filter by; falls back to the token branch.
     * @return List of sales.
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<SaleResponse>>> getTodaySales(
            @RequestParam(required = false) String companyOid,
            @RequestParam(required = false) String branchOid) {
        List<SaleResponse> sales = saleService.getTodaySales(companyOid, branchOid);
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, sales);
    }

    /**
     * Retrieves sales by date.
     *
     * <p>The owning company comes from the session token; when the session has
     * none, the {@code companyOid} parameter is used instead. The branch comes
     * from {@code branchOid} when sent, otherwise from the session token, and
     * when neither exists no branch filter is applied.</p>
     *
     * @param companyOid Owning company, used when the session has no company claim.
     * @param branchOid Optional branch to filter by; falls back to the token branch.
     * @param startDate Start date.
     * @param endDate End date.
     * @return List of sales.
     */
    @GetMapping("/date-range")
    public ResponseEntity<ApiResponse<List<SaleResponse>>> getSalesByDateRange(
            @RequestParam(required = false) String companyOid,
            @RequestParam(required = false) String branchOid,
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate) {
        List<SaleResponse> sales = saleService.getSalesByDateRange(companyOid, startDate, endDate, branchOid);
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, sales);
    }

    /**
     * Retrieves one cursor page of sales by date range with an optional product name filter.
     *
     * <p>The owning company comes from the session token; when the session has
     * none, the {@code companyOid} parameter is used instead. The branch comes
     * from {@code branchOid} when sent, otherwise from the session token, and
     * when neither exists no branch filter is applied. The product filter
     * matches any sale line whose product name contains the term, ignoring
     * case. Navigation is keyset based: send back the {@code nextCursor} or
     * {@code previousCursor} of a response.</p>
     *
     * @param companyOid Owning company, used when the session has no company claim.
     * @param branchOid Optional branch to filter by; falls back to the token branch.
     * @param startDate Start date.
     * @param endDate End date.
     * @param productName Optional product name fragment to filter by.
     * @param sortBy Sort field: {@code date} or {@code total}.
     * @param sortDirection Sort direction: {@code asc} or {@code desc}.
     * @param cursor Opaque boundary cursor, absent for the first page.
     * @param direction Navigation direction: {@code next} or {@code previous}.
     * @param size Page size.
     * @return Cursor page of sales.
     */
    @GetMapping("/date-range/page")
    public ResponseEntity<ApiResponse<CursorPageResponse<SaleResponse>>> getSalesHistoryPage(
            @RequestParam(required = false) String companyOid,
            @RequestParam(required = false) String branchOid,
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate,
            @RequestParam(required = false) String productName,
            @RequestParam(defaultValue = SaleConstants.SALES_HISTORY_SORT_DATE) String sortBy,
            @RequestParam(defaultValue = SaleConstants.SALES_HISTORY_SORT_DIRECTION_DESC) String sortDirection,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = CursorConstants.DIRECTION_NEXT) String direction,
            @RequestParam(defaultValue = SaleConstants.SALES_HISTORY_PAGE_DEFAULT_SIZE) int size) {
        CursorPageResponse<SaleResponse> sales = saleService.getSalesHistoryPage(
                companyOid, startDate, endDate, branchOid, productName, sortBy, sortDirection, cursor, direction, size);
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, sales);
    }

    /**
     * Retrieves the aggregated summary of the sales history.
     *
     * <p>Uses the same company, branch and date range as the history list and
     * includes the expenses of the company range (expenses carry no branch).
     * Gross profit and net profit are calculated by the backend.</p>
     *
     * @param companyOid Owning company, used when the session has no company claim.
     * @param branchOid Optional branch to filter sales by; falls back to the token branch.
     * @param startDate Start date.
     * @param endDate End date.
     * @return Summary with the totals, gross profit and net profit.
     */
    @GetMapping("/history-summary")
    public ResponseEntity<ApiResponse<SaleHistorySummaryResponse>> getHistorySummary(
            @RequestParam(required = false) String companyOid,
            @RequestParam(required = false) String branchOid,
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate) {
        SaleHistorySummaryResponse summary = saleService.getHistorySummary(companyOid, startDate, endDate, branchOid);
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, summary);
    }
}
