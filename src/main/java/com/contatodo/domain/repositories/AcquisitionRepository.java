package com.contatodo.domain.repositories;

import com.contatodo.domain.entities.Acquisition;
import com.contatodo.domain.model.CompanyOid;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository port for acquisitions.
 */
public interface AcquisitionRepository {

    /**
     * Saves an acquisition.
     *
     * @param acquisition Acquisition to save.
     * @return Saved acquisition.
     */
    Acquisition save(Acquisition acquisition);

    /**
     * Finds acquisitions of the given company by date range.
     *
     * @param companyOid Owning company, {@code null} keeps acquisitions without a company.
     * @param startDate Start date.
     * @param endDate End date.
     * @return List of acquisitions.
     */
    List<Acquisition> findByAcquisitionDateBetween(CompanyOid companyOid, LocalDateTime startDate, LocalDateTime endDate);

    /**
     * Finds a cursor page of acquisitions of the given company within a date range.
     *
     * <p>The results are ordered by acquisition date descending so the most
     * recent acquisitions come first. The cursor is the acquisition date and
     * identifier of the last item already shown; when it is present only the
     * records after it are returned. The identifier breaks the date ties so
     * the page boundaries stay stable.</p>
     *
     * @param companyOid Owning company, {@code null} keeps acquisitions without a company.
     * @param startDate Start date.
     * @param endDate End date.
     * @param cursorDate Acquisition date of the boundary item, or null for the first page.
     * @param cursorId Identifier of the boundary item, or null for the first page.
     * @param limit Maximum number of items to return.
     * @param forward True to move after the cursor, false to move before it.
     * @return Matching acquisitions in navigation order.
     */
    List<Acquisition> findCursorPageByAcquisitionDateBetween(
            CompanyOid companyOid,
            LocalDateTime startDate,
            LocalDateTime endDate,
            LocalDateTime cursorDate,
            String cursorId,
            int limit,
            boolean forward
    );

    /**
     * Finds acquisitions by product OID.
     *
     * @param productOid Product OID.
     * @return List of acquisitions for the product.
     */
    List<Acquisition> findByProductOid(String productOid);
}
