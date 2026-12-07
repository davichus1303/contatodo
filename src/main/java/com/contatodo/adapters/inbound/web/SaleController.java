package com.contatodo.adapters.inbound.web;

import com.contatodo.application.dto.request.CreateSaleRequest;
import com.contatodo.application.dto.response.SaleHistorySummaryResponse;
import com.contatodo.application.dto.response.SaleResponse;
import com.contatodo.application.services.SaleService;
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
     * none, the {@code companyOid} parameter is used instead.</p>
     *
     * @param companyOid Owning company, used when the session has no company claim.
     * @return List of sales.
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<SaleResponse>>> getTodaySales(
            @RequestParam(required = false) String companyOid) {
        List<SaleResponse> sales = saleService.getTodaySales(companyOid);
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, sales);
    }

    /**
     * Retrieves sales by date.
     *
     * <p>The owning company comes from the session token; when the session has
     * none, the {@code companyOid} parameter is used instead.</p>
     *
     * @param companyOid Owning company, used when the session has no company claim.
     * @param startDate Start date.
     * @param endDate End date.
     * @return List of sales.
     */
    @GetMapping("/date-range")
    public ResponseEntity<ApiResponse<List<SaleResponse>>> getSalesByDateRange(
            @RequestParam(required = false) String companyOid,
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate) {
        List<SaleResponse> sales = saleService.getSalesByDateRange(companyOid, startDate, endDate);
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, sales);
    }

    /**
     * Retrieves the aggregated summary of the sales history.
     *
     * <p>Uses the same company and date range as the history list and includes
     * the expenses of the range. Gross profit and net profit are calculated by
     * the backend.</p>
     *
     * @param companyOid Owning company, used when the session has no company claim.
     * @param startDate Start date.
     * @param endDate End date.
     * @return Summary with the totals, gross profit and net profit.
     */
    @GetMapping("/history-summary")
    public ResponseEntity<ApiResponse<SaleHistorySummaryResponse>> getHistorySummary(
            @RequestParam(required = false) String companyOid,
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate) {
        SaleHistorySummaryResponse summary = saleService.getHistorySummary(companyOid, startDate, endDate);
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, summary);
    }
}
