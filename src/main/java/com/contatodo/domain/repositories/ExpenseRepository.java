package com.contatodo.domain.repositories;

import com.contatodo.domain.entities.Expense;
import com.contatodo.domain.model.CompanyOid;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository port for expenses.
 */
public interface ExpenseRepository {

    /**
     * Saves an expense.
     *
     * @param expense Expense to save.
     * @return Saved expense.
     */
    Expense save(Expense expense);

    /**
     * Finds all active and non-deleted expenses ordered from newest to oldest.
     *
     * @return List of expenses ordered by created date descending.
     */
    List<Expense> findActiveAndNotDeletedOrderByCreatedDateDesc();

    /**
     * Finds an expense by ID.
     *
     * @param id Expense ID.
     * @return Expense if found, null otherwise.
     */
    Expense findById(String id);

    /**
     * Finds all active and non-deleted expenses within a date range.
     *
     * @param startDate Start of date range (inclusive).
     * @param endDate End of date range (inclusive).
     * @return List of expenses within the date range.
     */
    List<Expense> findActiveAndNotDeletedByDateRange(LocalDateTime startDate, LocalDateTime endDate);

    /**
     * Finds all active and non-deleted expenses of a company within a date range.
     *
     * <p>The company is explicit so the history summary can scope expenses to
     * the same company it resolved for the sales, including a root session that
     * selected a company in the UI.</p>
     *
     * @param companyOid Owning company.
     * @param startDate Start of date range (inclusive).
     * @param endDate End of date range (inclusive).
     * @return List of expenses within the date range.
     */
    List<Expense> findActiveAndNotDeletedByCompanyAndDateRange(
            CompanyOid companyOid,
            LocalDateTime startDate,
            LocalDateTime endDate
    );
}
