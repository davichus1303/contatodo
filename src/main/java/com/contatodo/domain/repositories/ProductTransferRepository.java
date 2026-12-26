package com.contatodo.domain.repositories;

import com.contatodo.domain.entities.ProductTransfer;
import com.contatodo.domain.model.CompanyOid;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Port for product transfer persistence operations.
 */
public interface ProductTransferRepository {

    /**
     * Saves a product transfer.
     *
     * @param productTransfer Product transfer to save.
     * @return Saved product transfer.
     */
    ProductTransfer save(ProductTransfer productTransfer);

    /**
     * Finds a non-deleted product transfer by identifier inside the given company.
     *
     * @param companyOid Owning company, {@code null} keeps transfers without a company.
     * @param id Transfer identifier.
     * @return Optional matching transfer, empty when it does not exist or is deleted.
     */
    Optional<ProductTransfer> findNotDeletedByIdAndCompany(CompanyOid companyOid, String id);

    /**
     * Finds a cursor page of non-deleted transfers for the given company.
     *
     * <p>Sorting is limited to the creation date; the identifier breaks the
     * date ties so the page boundaries stay stable. The cursor carries the
     * creation date and identifier of the boundary item.</p>
     *
     * @param companyOid Owning company, {@code null} keeps transfers without a company.
     * @param startDate Inclusive lower bound of the creation date range.
     * @param endDate Inclusive upper bound of the creation date range.
     * @param ascending Whether the sort is ascending.
     * @param cursorDate Creation date of the boundary item, or null for the first page.
     * @param cursorId Identifier of the boundary item, or null for the first page.
     * @param limit Maximum number of items to return.
     * @param forward True to move after the cursor, false to move before it.
     * @return Matching transfers in navigation order.
     */
    List<ProductTransfer> findCursorPageNotDeleted(
            CompanyOid companyOid,
            LocalDateTime startDate,
            LocalDateTime endDate,
            boolean ascending,
            LocalDateTime cursorDate,
            String cursorId,
            int limit,
            boolean forward
    );
}
