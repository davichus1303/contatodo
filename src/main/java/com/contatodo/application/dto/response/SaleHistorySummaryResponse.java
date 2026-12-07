package com.contatodo.application.dto.response;

/**
 * Response DTO with the aggregated metrics shown in the sales history summary.
 *
 * <p>Every value is computed by the backend for the same company and date range
 * used to load the sales history. Gross profit is the revenue minus the real
 * cost of the products sold; net profit is the gross profit minus the expenses
 * registered in the range.</p>
 */
public class SaleHistorySummaryResponse {

    private Long totalSales;
    private Double totalRevenue;
    private Double totalCost;
    private Double grossProfit;
    private Double totalExpenses;
    private Double netProfit;

    /**
     * Creates an empty summary response.
     */
    public SaleHistorySummaryResponse() {
    }

    /**
     * Creates a summary response with every metric set.
     *
     * @param totalSales Number of sales.
     * @param totalRevenue Sum of the sale prices.
     * @param totalCost Sum of the real cost of the products sold.
     * @param grossProfit Revenue minus cost.
     * @param totalExpenses Sum of the expenses in the range.
     * @param netProfit Gross profit minus expenses.
     */
    public SaleHistorySummaryResponse(
            Long totalSales,
            Double totalRevenue,
            Double totalCost,
            Double grossProfit,
            Double totalExpenses,
            Double netProfit
    ) {
        this.totalSales = totalSales;
        this.totalRevenue = totalRevenue;
        this.totalCost = totalCost;
        this.grossProfit = grossProfit;
        this.totalExpenses = totalExpenses;
        this.netProfit = netProfit;
    }

    public Long getTotalSales() {
        return totalSales;
    }

    public void setTotalSales(Long totalSales) {
        this.totalSales = totalSales;
    }

    public Double getTotalRevenue() {
        return totalRevenue;
    }

    public void setTotalRevenue(Double totalRevenue) {
        this.totalRevenue = totalRevenue;
    }

    public Double getTotalCost() {
        return totalCost;
    }

    public void setTotalCost(Double totalCost) {
        this.totalCost = totalCost;
    }

    public Double getGrossProfit() {
        return grossProfit;
    }

    public void setGrossProfit(Double grossProfit) {
        this.grossProfit = grossProfit;
    }

    public Double getTotalExpenses() {
        return totalExpenses;
    }

    public void setTotalExpenses(Double totalExpenses) {
        this.totalExpenses = totalExpenses;
    }

    public Double getNetProfit() {
        return netProfit;
    }

    public void setNetProfit(Double netProfit) {
        this.netProfit = netProfit;
    }
}
