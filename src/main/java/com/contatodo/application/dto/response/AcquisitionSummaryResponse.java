package com.contatodo.application.dto.response;

/**
 * Response DTO with the aggregated totals shown in the acquisitions page.
 *
 * <p>Every value is computed by the backend for the same company and date range
 * used to load the acquisitions, so the totals stay correct across pages.</p>
 */
public class AcquisitionSummaryResponse {

    private Double totalInvestment;
    private Double totalExpenses;

    /**
     * Creates an empty summary response.
     */
    public AcquisitionSummaryResponse() {
    }

    /**
     * Creates a summary response with every total set.
     *
     * @param totalInvestment Sum of the investment acquisitions.
     * @param totalExpenses Sum of the expense acquisitions.
     */
    public AcquisitionSummaryResponse(Double totalInvestment, Double totalExpenses) {
        this.totalInvestment = totalInvestment;
        this.totalExpenses = totalExpenses;
    }

    /**
     * Gets the total investment.
     *
     * @return Total investment.
     */
    public Double getTotalInvestment() {
        return totalInvestment;
    }

    /**
     * Sets the total investment.
     *
     * @param totalInvestment Total investment.
     */
    public void setTotalInvestment(Double totalInvestment) {
        this.totalInvestment = totalInvestment;
    }

    /**
     * Gets the total expenses.
     *
     * @return Total expenses.
     */
    public Double getTotalExpenses() {
        return totalExpenses;
    }

    /**
     * Sets the total expenses.
     *
     * @param totalExpenses Total expenses.
     */
    public void setTotalExpenses(Double totalExpenses) {
        this.totalExpenses = totalExpenses;
    }
}
