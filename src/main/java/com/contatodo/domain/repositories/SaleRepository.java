package com.contatodo.domain.repositories;

import com.contatodo.domain.entities.Sale;
import com.contatodo.domain.model.CompanyOid;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Port for sale persistence operations.
 */
public interface SaleRepository {

    /**
     * Saves a sale.
     *
     * @param sale Sale to save.
     * @return Saved sale.
     */
    Sale save(Sale sale);

    /**
     * Atomically reserves the next sale number for the given company and date.
     *
     * <p>Implementations must guarantee that concurrent calls receive distinct,
     * consecutive values. This replaces reading the whole day of sales to
     * compute a maximum, which could assign the same number twice.</p>
     *
     * @param companyOid Owning company, {@code null} keeps sales without a company.
     * @param date Date for which the number is reserved.
     * @return Next sequential sale number for that company and date.
     */
    long nextDailySaleNumber(CompanyOid companyOid, LocalDate date);

    /**
     * Finds sales on a specific date for the given company.
     *
     * @param companyOid Owning company, {@code null} keeps sales without a company.
     * @param date Sale date.
     * @return List of sales.
     */
    List<Sale> findBySaleDate(CompanyOid companyOid, LocalDate date);

    /**
     * Finds sales within a date range for the given company.
     *
     * @param companyOid Owning company, {@code null} keeps sales without a company.
     * @param startOfDay Start of the range.
     * @param endOfDay End of the range.
     * @return List of sales.
     */
    List<Sale> findBySaleDateBetween(CompanyOid companyOid, LocalDateTime startOfDay, LocalDateTime endOfDay);

    /**
     * Finds a cursor page of sales within a date range for the given company.
     *
     * <p>When {@code productName} is not blank only the sales containing a
     * product whose name matches that fragment are returned. Sorting is limited
     * to the whitelisted fields resolved by the application layer. The cursor
     * carries the sort value and identifier of the boundary item; the
     * identifier breaks the sort-value ties so the page boundaries stay
     * stable.</p>
     *
     * @param companyOid Owning company, {@code null} keeps sales without a company.
     * @param startOfDay Start of the range.
     * @param endOfDay End of the range.
     * @param productName Optional product name fragment to filter by.
     * @param sortBy Sort field: {@code date} or {@code total}.
     * @param ascending Whether the sort is ascending.
     * @param cursorTotal Total sale price of the boundary item, used when sorting by total.
     * @param cursorDate Sale date of the boundary item, used when sorting by date.
     * @param cursorId Identifier of the boundary item, or null for the first page.
     * @param limit Maximum number of items to return.
     * @param forward True to move after the cursor, false to move before it.
     * @return Matching sales in navigation order.
     */
    List<Sale> findCursorPageBySaleDateBetween(
            CompanyOid companyOid,
            LocalDateTime startOfDay,
            LocalDateTime endOfDay,
            String productName,
            String sortBy,
            boolean ascending,
            Double cursorTotal,
            LocalDateTime cursorDate,
            String cursorId,
            int limit,
            boolean forward
    );
}
