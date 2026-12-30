package com.contatodo.adapters.inbound.web;

import com.contatodo.application.dto.response.CursorPageResponse;
import com.contatodo.application.dto.response.SaleHistorySummaryResponse;
import com.contatodo.application.dto.response.SaleResponse;
import com.contatodo.application.services.SaleService;
import com.contatodo.infrastructure.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web slice tests for {@link SaleController} verifying optional branch binding.
 */
@WebMvcTest(SaleController.class)
@AutoConfigureMockMvc(addFilters = false)
class SaleControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SaleService saleService;

    @MockBean
    private JwtService jwtService;

    @Test
    void getTodaySalesPassesBranchOidWhenProvided() throws Exception {
        SaleResponse sale = new SaleResponse();
        sale.setBranchOid("branch-1");
        when(saleService.getTodaySales("company-1", "branch-1")).thenReturn(List.of(sale));

        mockMvc.perform(get("/sales")
                        .param("companyOid", "company-1")
                        .param("branchOid", "branch-1")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].branchOid").value("branch-1"));

        verify(saleService).getTodaySales("company-1", "branch-1");
    }

    @Test
    void getTodaySalesWithoutBranchPassesNullBranch() throws Exception {
        when(saleService.getTodaySales("company-1", null)).thenReturn(List.of());

        mockMvc.perform(get("/sales").param("companyOid", "company-1"))
                .andExpect(status().isOk());

        verify(saleService).getTodaySales("company-1", null);
    }

    @Test
    void getSalesByDateRangePassesBranchOidWhenProvided() throws Exception {
        LocalDate start = LocalDate.of(2026, 9, 1);
        LocalDate end = LocalDate.of(2026, 9, 30);
        when(saleService.getSalesByDateRange("company-1", start, end, "branch-2")).thenReturn(List.of());

        mockMvc.perform(get("/sales/date-range")
                        .param("companyOid", "company-1")
                        .param("branchOid", "branch-2")
                        .param("startDate", "2026-09-01")
                        .param("endDate", "2026-09-30"))
                .andExpect(status().isOk());

        verify(saleService).getSalesByDateRange("company-1", start, end, "branch-2");
    }

    @Test
    void getSalesHistoryPagePassesBranchOidAndKeepsOtherParams() throws Exception {
        LocalDate start = LocalDate.of(2026, 9, 1);
        LocalDate end = LocalDate.of(2026, 9, 30);
        CursorPageResponse<SaleResponse> page = new CursorPageResponse<>(List.of(), 10, false, false, null, null);
        when(saleService.getSalesHistoryPage(
                "company-1", start, end, "branch-1", "cafe", "total", "asc", null, "next", 10))
                .thenReturn(page);

        mockMvc.perform(get("/sales/date-range/page")
                        .param("companyOid", "company-1")
                        .param("branchOid", "branch-1")
                        .param("startDate", "2026-09-01")
                        .param("endDate", "2026-09-30")
                        .param("productName", "cafe")
                        .param("sortBy", "total")
                        .param("sortDirection", "asc")
                        .param("direction", "next")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.size").value(10));

        verify(saleService).getSalesHistoryPage(
                "company-1", start, end, "branch-1", "cafe", "total", "asc", null, "next", 10);
    }

    @Test
    void getSalesHistoryPageWithoutBranchPassesNullBranch() throws Exception {
        LocalDate start = LocalDate.of(2026, 9, 1);
        LocalDate end = LocalDate.of(2026, 9, 30);
        CursorPageResponse<SaleResponse> page = new CursorPageResponse<>(List.of(), 10, false, false, null, null);
        when(saleService.getSalesHistoryPage(
                "company-1", start, end, null, null, "date", "desc", null, "next", 10))
                .thenReturn(page);

        mockMvc.perform(get("/sales/date-range/page")
                        .param("companyOid", "company-1")
                        .param("startDate", "2026-09-01")
                        .param("endDate", "2026-09-30"))
                .andExpect(status().isOk());

        verify(saleService).getSalesHistoryPage(
                "company-1", start, end, null, null, "date", "desc", null, "next", 10);
    }

    @Test
    void getHistorySummaryPassesBranchOidWhenProvided() throws Exception {
        LocalDate start = LocalDate.of(2026, 9, 1);
        LocalDate end = LocalDate.of(2026, 9, 30);
        when(saleService.getHistorySummary("company-1", start, end, "branch-3"))
                .thenReturn(new SaleHistorySummaryResponse(1L, 20.0, 8.0, 12.0, 0.0, 12.0));

        mockMvc.perform(get("/sales/history-summary")
                        .param("companyOid", "company-1")
                        .param("branchOid", "branch-3")
                        .param("startDate", "2026-09-01")
                        .param("endDate", "2026-09-30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalRevenue").value(20.0));

        verify(saleService).getHistorySummary("company-1", start, end, "branch-3");
    }

    @Test
    void getHistorySummaryWithoutBranchPassesNullBranch() throws Exception {
        LocalDate start = LocalDate.of(2026, 9, 1);
        LocalDate end = LocalDate.of(2026, 9, 30);
        when(saleService.getHistorySummary("company-1", start, end, null))
                .thenReturn(new SaleHistorySummaryResponse());

        mockMvc.perform(get("/sales/history-summary")
                        .param("companyOid", "company-1")
                        .param("startDate", "2026-09-01")
                        .param("endDate", "2026-09-30"))
                .andExpect(status().isOk());

        verify(saleService).getHistorySummary("company-1", start, end, null);
    }
}
