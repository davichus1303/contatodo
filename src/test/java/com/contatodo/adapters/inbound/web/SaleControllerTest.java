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
 * Web slice tests for {@link SaleController} verifying optional branch binding and branch scope flags.
 */
@WebMvcTest(SaleController.class)
@AutoConfigureMockMvc(addFilters = false)
class SaleControllerTest {

    private static final LocalDate START = LocalDate.of(2026, 9, 1);
    private static final LocalDate END = LocalDate.of(2026, 9, 30);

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
        when(saleService.getTodaySales("company-1", "branch-1", false, false)).thenReturn(List.of(sale));

        mockMvc.perform(get("/sales")
                        .param("companyOid", "company-1")
                        .param("branchOid", "branch-1")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].branchOid").value("branch-1"));

        verify(saleService).getTodaySales("company-1", "branch-1", false, false);
    }

    @Test
    void getTodaySalesWithoutBranchDefaultsFlagsToFalse() throws Exception {
        when(saleService.getTodaySales("company-1", null, false, false)).thenReturn(List.of());

        mockMvc.perform(get("/sales").param("companyOid", "company-1"))
                .andExpect(status().isOk());

        verify(saleService).getTodaySales("company-1", null, false, false);
    }

    @Test
    void getTodaySalesPassesAllBranchesAndWithoutBranchFlags() throws Exception {
        when(saleService.getTodaySales("company-1", null, true, false)).thenReturn(List.of());
        when(saleService.getTodaySales("company-1", null, false, true)).thenReturn(List.of());

        mockMvc.perform(get("/sales")
                        .param("companyOid", "company-1")
                        .param("allBranches", "true"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/sales")
                        .param("companyOid", "company-1")
                        .param("withoutBranch", "true"))
                .andExpect(status().isOk());

        verify(saleService).getTodaySales("company-1", null, true, false);
        verify(saleService).getTodaySales("company-1", null, false, true);
    }

    @Test
    void getSalesByDateRangePassesBranchOidWhenProvided() throws Exception {
        when(saleService.getSalesByDateRange("company-1", START, END, "branch-2", false, false)).thenReturn(List.of());

        mockMvc.perform(get("/sales/date-range")
                        .param("companyOid", "company-1")
                        .param("branchOid", "branch-2")
                        .param("startDate", "2026-09-01")
                        .param("endDate", "2026-09-30"))
                .andExpect(status().isOk());

        verify(saleService).getSalesByDateRange("company-1", START, END, "branch-2", false, false);
    }

    @Test
    void getSalesByDateRangePassesScopeFlags() throws Exception {
        when(saleService.getSalesByDateRange("company-1", START, END, null, true, false)).thenReturn(List.of());
        when(saleService.getSalesByDateRange("company-1", START, END, null, false, true)).thenReturn(List.of());

        mockMvc.perform(get("/sales/date-range")
                        .param("companyOid", "company-1")
                        .param("startDate", "2026-09-01")
                        .param("endDate", "2026-09-30")
                        .param("allBranches", "true"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/sales/date-range")
                        .param("companyOid", "company-1")
                        .param("startDate", "2026-09-01")
                        .param("endDate", "2026-09-30")
                        .param("withoutBranch", "true"))
                .andExpect(status().isOk());

        verify(saleService).getSalesByDateRange("company-1", START, END, null, true, false);
        verify(saleService).getSalesByDateRange("company-1", START, END, null, false, true);
    }

    @Test
    void getSalesHistoryPagePassesBranchOidAndKeepsOtherParams() throws Exception {
        CursorPageResponse<SaleResponse> page = new CursorPageResponse<>(List.of(), 10, false, false, null, null);
        when(saleService.getSalesHistoryPage(
                "company-1", START, END, "branch-1", "cafe", "total", "asc", null, "next", 10, false, false))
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
                "company-1", START, END, "branch-1", "cafe", "total", "asc", null, "next", 10, false, false);
    }

    @Test
    void getSalesHistoryPageWithoutBranchDefaultsFlagsToFalse() throws Exception {
        CursorPageResponse<SaleResponse> page = new CursorPageResponse<>(List.of(), 10, false, false, null, null);
        when(saleService.getSalesHistoryPage(
                "company-1", START, END, null, null, "date", "desc", null, "next", 10, false, false))
                .thenReturn(page);

        mockMvc.perform(get("/sales/date-range/page")
                        .param("companyOid", "company-1")
                        .param("startDate", "2026-09-01")
                        .param("endDate", "2026-09-30"))
                .andExpect(status().isOk());

        verify(saleService).getSalesHistoryPage(
                "company-1", START, END, null, null, "date", "desc", null, "next", 10, false, false);
    }

    @Test
    void getSalesHistoryPagePassesAllBranchesAndWithoutBranchFlags() throws Exception {
        CursorPageResponse<SaleResponse> page = new CursorPageResponse<>(List.of(), 10, false, false, null, null);
        when(saleService.getSalesHistoryPage(
                "company-1", START, END, null, null, "date", "desc", null, "next", 10, true, false))
                .thenReturn(page);
        when(saleService.getSalesHistoryPage(
                "company-1", START, END, null, null, "date", "desc", null, "next", 10, false, true))
                .thenReturn(page);

        mockMvc.perform(get("/sales/date-range/page")
                        .param("companyOid", "company-1")
                        .param("startDate", "2026-09-01")
                        .param("endDate", "2026-09-30")
                        .param("allBranches", "true"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/sales/date-range/page")
                        .param("companyOid", "company-1")
                        .param("startDate", "2026-09-01")
                        .param("endDate", "2026-09-30")
                        .param("withoutBranch", "true"))
                .andExpect(status().isOk());

        verify(saleService).getSalesHistoryPage(
                "company-1", START, END, null, null, "date", "desc", null, "next", 10, true, false);
        verify(saleService).getSalesHistoryPage(
                "company-1", START, END, null, null, "date", "desc", null, "next", 10, false, true);
    }

    @Test
    void getHistorySummaryPassesBranchOidWhenProvided() throws Exception {
        when(saleService.getHistorySummary("company-1", START, END, "branch-3", false, false))
                .thenReturn(new SaleHistorySummaryResponse(1L, 20.0, 8.0, 12.0, 0.0, 12.0));

        mockMvc.perform(get("/sales/history-summary")
                        .param("companyOid", "company-1")
                        .param("branchOid", "branch-3")
                        .param("startDate", "2026-09-01")
                        .param("endDate", "2026-09-30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalRevenue").value(20.0));

        verify(saleService).getHistorySummary("company-1", START, END, "branch-3", false, false);
    }

    @Test
    void getHistorySummaryWithoutBranchDefaultsFlagsToFalse() throws Exception {
        when(saleService.getHistorySummary("company-1", START, END, null, false, false))
                .thenReturn(new SaleHistorySummaryResponse());

        mockMvc.perform(get("/sales/history-summary")
                        .param("companyOid", "company-1")
                        .param("startDate", "2026-09-01")
                        .param("endDate", "2026-09-30"))
                .andExpect(status().isOk());

        verify(saleService).getHistorySummary("company-1", START, END, null, false, false);
    }

    @Test
    void getHistorySummaryPassesAllBranchesAndWithoutBranchFlags() throws Exception {
        when(saleService.getHistorySummary("company-1", START, END, null, true, false))
                .thenReturn(new SaleHistorySummaryResponse());
        when(saleService.getHistorySummary("company-1", START, END, null, false, true))
                .thenReturn(new SaleHistorySummaryResponse());

        mockMvc.perform(get("/sales/history-summary")
                        .param("companyOid", "company-1")
                        .param("startDate", "2026-09-01")
                        .param("endDate", "2026-09-30")
                        .param("allBranches", "true"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/sales/history-summary")
                        .param("companyOid", "company-1")
                        .param("startDate", "2026-09-01")
                        .param("endDate", "2026-09-30")
                        .param("withoutBranch", "true"))
                .andExpect(status().isOk());

        verify(saleService).getHistorySummary("company-1", START, END, null, true, false);
        verify(saleService).getHistorySummary("company-1", START, END, null, false, true);
    }
}
