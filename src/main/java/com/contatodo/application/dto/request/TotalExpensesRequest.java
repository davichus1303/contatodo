package com.contatodo.application.dto.request;

import com.contatodo.shared.constants.ValidationConstants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Request DTO for obtaining total expenses within a date range.
 */
public class TotalExpensesRequest {

    @NotBlank(message = ValidationConstants.START_DATE_NOT_BLANK)
    private String startDate;

    @NotBlank(message = ValidationConstants.END_DATE_NOT_BLANK)
    private String endDate;

    /**
     * Creates an empty total expenses request.
     */
    public TotalExpensesRequest() {
    }

    public String getStartDate() {
        return startDate;
    }

    public void setStartDate(String startDate) {
        this.startDate = startDate;
    }

    public String getEndDate() {
        return endDate;
    }

    public void setEndDate(String endDate) {
        this.endDate = endDate;
    }
}
