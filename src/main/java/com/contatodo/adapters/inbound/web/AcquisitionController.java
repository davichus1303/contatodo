package com.contatodo.adapters.inbound.web;

import com.contatodo.application.dto.request.CreateAcquisitionRequest;
import com.contatodo.application.dto.response.AcquisitionResponse;
import com.contatodo.application.dto.response.AcquisitionSummaryResponse;
import com.contatodo.application.dto.response.CursorPageResponse;
import com.contatodo.application.services.AcquisitionService;
import com.contatodo.shared.constants.AcquisitionConstants;
import com.contatodo.shared.constants.CursorConstants;
import com.contatodo.shared.constants.ResponseConstants;
import com.contatodo.shared.response.ApiResponse;
import com.contatodo.shared.response.WebResponses;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

/**
 * REST controller for acquisition endpoints.
 */
@RestController
@RequestMapping("/acquisitions")
public class AcquisitionController {

    private final AcquisitionService acquisitionService;

    /**
     * Creates an acquisition controller.
     *
     * @param acquisitionService Acquisition service.
     */
    public AcquisitionController(AcquisitionService acquisitionService) {
        this.acquisitionService = acquisitionService;
    }

    /**
     * Registers a new acquisition.
     *
     * @param request Create acquisition request.
     * @return Created acquisition response.
     */
    @PostMapping
    public ResponseEntity<ApiResponse<AcquisitionResponse>> registerAcquisition(
      @RequestBody CreateAcquisitionRequest request) {
        AcquisitionResponse acquisition = acquisitionService.registerAcquisition(request);
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, acquisition);
    }

    /**
     * Retrieves acquisitions.
     * By default, returns today's acquisitions.
     * Supports optional date range filtering.
     *
     * @param companyOid Company selected by a root session.
     * @param startDate Optional start date.
     * @param endDate Optional end date.
     * @return List of acquisition responses.
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<AcquisitionResponse>>> getAcquisitions(
            @RequestParam(required = false) String companyOid,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate
    ) {
        List<AcquisitionResponse> acquisitions = acquisitionService.getAcquisitions(companyOid, startDate, endDate);
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, acquisitions);
    }

    /**
     * Retrieves one cursor page of acquisitions within a date range.
     *
     * <p>By default, uses today's range. The owning company comes from the
     * session token; when the session has none, the {@code companyOid}
     * parameter is used instead. Navigation is keyset based: send back the
     * {@code nextCursor} or {@code previousCursor} of a response.</p>
     *
     * @param companyOid Company selected by a root session.
     * @param startDate Optional start date.
     * @param endDate Optional end date.
     * @param cursor Opaque boundary cursor, absent for the first page.
     * @param direction Navigation direction: {@code next} or {@code previous}.
     * @param size Page size.
     * @return Cursor page of acquisition responses.
     */
    @GetMapping("/page")
    public ResponseEntity<ApiResponse<CursorPageResponse<AcquisitionResponse>>> getAcquisitionsPage(
            @RequestParam(required = false) String companyOid,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = CursorConstants.DIRECTION_NEXT) String direction,
            @RequestParam(defaultValue = AcquisitionConstants.ACQUISITIONS_PAGE_DEFAULT_SIZE) int size
    ) {
        CursorPageResponse<AcquisitionResponse> acquisitions = acquisitionService.getAcquisitionsPage(
                companyOid, startDate, endDate, cursor, direction, size);
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, acquisitions);
    }

    /**
     * Retrieves the aggregated totals of the acquisitions within a date range.
     *
     * <p>Uses the same company and date range as the paginated list so the
     * totals stay correct independently of the visible page.</p>
     *
     * @param companyOid Company selected by a root session.
     * @param startDate Optional start date.
     * @param endDate Optional end date.
     * @return Aggregated investment and expense totals.
     */
    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<AcquisitionSummaryResponse>> getAcquisitionsSummary(
            @RequestParam(required = false) String companyOid,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate
    ) {
        AcquisitionSummaryResponse summary = acquisitionService.getAcquisitionsSummary(companyOid, startDate, endDate);
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, summary);
    }
}
