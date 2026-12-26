package com.contatodo.adapters.outbound.persistence.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;

/**
 * MongoDB document for product transfers between branches.
 *
 * <p>Deleted transfers are kept as history: the {@code isDeleted} flag hides
 * them from listings while the document preserves the record and the stock
 * lines that were reverted.</p>
 *
 * <p>The listing filters by company and pages by creation date, so the
 * company/date index keeps the keyset navigation cheap.</p>
 */
@Document(collection = "productTransfers")
@CompoundIndex(
        name = "company_created_date",
        def = "{'companyOid': 1, 'createdDate': -1, '_id': -1}"
)
public class ProductTransferDocument {

    @Id
    private String id;
    private List<ProductTransferItemDocument> products;
    private String byUserOid;
    private String companyOid;
    private LocalDateTime createdDate;
    private LocalDateTime updatedDate;
    private Boolean isDeleted;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public List<ProductTransferItemDocument> getProducts() {
        return products;
    }

    public void setProducts(List<ProductTransferItemDocument> products) {
        this.products = products;
    }

    public String getByUserOid() {
        return byUserOid;
    }

    public void setByUserOid(String byUserOid) {
        this.byUserOid = byUserOid;
    }

    public String getCompanyOid() {
        return companyOid;
    }

    public void setCompanyOid(String companyOid) {
        this.companyOid = companyOid;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }

    public LocalDateTime getUpdatedDate() {
        return updatedDate;
    }

    public void setUpdatedDate(LocalDateTime updatedDate) {
        this.updatedDate = updatedDate;
    }

    public Boolean getIsDeleted() {
        return isDeleted;
    }

    public void setIsDeleted(Boolean isDeleted) {
        this.isDeleted = isDeleted;
    }
}
