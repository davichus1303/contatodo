package com.contatodo.adapters.outbound.persistence.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;

/**
 * MongoDB document for sales.
 *
 * <p>New sales persist their product lines in {@code products}. The singular
 * {@code productOid}, {@code productName}, {@code quantity} and
 * {@code unitOfMeasureOid} fields are kept only so sales created before the
 * multi-product redesign can still be read. Optional payment method lines are
 * persisted in {@code paymentMethods}.</p>
 *
 * <p>The history filters by company, optional branch and date range and can
 * be sorted by date or by total, so each sort field has its own compound index
 * with and without the branch scope. Sales created before branch tracking carry
 * no {@code branchOid} and only match reads without a branch filter.</p>
 */
@Document(collection = "sales")
@CompoundIndex(
        name = "company_sale_date",
        def = "{'companyOid': 1, 'saleDate': -1, '_id': -1}"
)
@CompoundIndex(
        name = "company_total_sale_price",
        def = "{'companyOid': 1, 'totalSalePrice': -1, '_id': -1}"
)
@CompoundIndex(
        name = "company_branch_sale_date",
        def = "{'companyOid': 1, 'branchOid': 1, 'saleDate': -1, '_id': -1}"
)
@CompoundIndex(
        name = "company_branch_total_sale_price",
        def = "{'companyOid': 1, 'branchOid': 1, 'totalSalePrice': -1, '_id': -1}"
)
public class SaleDocument {

    @Id
    private String id;
    private Long saleNumber;
    private List<SaleProductDocument> products;
    private List<SalePaymentMethodDocument> paymentMethods;
    private String productOid;
    private String productName;
    private String userOid;
    private String byUserOid;
    private String companyOid;
    private String branchOid;
    private Integer quantity;
    private String unitOfMeasureOid;
    private Double totalCost;
    private Double originalTotalPrice;
    private Double totalSalePrice;
    private LocalDateTime saleDate;
    private String notes;
    private LocalDateTime createdDate;
    private LocalDateTime updatedDate;
    private Boolean isDeleted;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public Long getSaleNumber() {
        return saleNumber;
    }

    public void setSaleNumber(Long saleNumber) {
        this.saleNumber = saleNumber;
    }

    public List<SaleProductDocument> getProducts() {
        return products;
    }

    public void setProducts(List<SaleProductDocument> products) {
        this.products = products;
    }

    public List<SalePaymentMethodDocument> getPaymentMethods() {
        return paymentMethods;
    }

    public void setPaymentMethods(List<SalePaymentMethodDocument> paymentMethods) {
        this.paymentMethods = paymentMethods;
    }

    public String getProductOid() {
        return productOid;
    }

    public void setProductOid(String productOid) {
        this.productOid = productOid;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getUserOid() {
        return userOid;
    }

    public void setUserOid(String userOid) {
        this.userOid = userOid;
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

    public String getBranchOid() {
        return branchOid;
    }

    public void setBranchOid(String branchOid) {
        this.branchOid = branchOid;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public String getUnitOfMeasureOid() {
        return unitOfMeasureOid;
    }

    public void setUnitOfMeasureOid(String unitOfMeasureOid) {
        this.unitOfMeasureOid = unitOfMeasureOid;
    }

    public Double getTotalCost() {
        return totalCost;
    }

    public void setTotalCost(Double totalCost) {
        this.totalCost = totalCost;
    }

    public Double getOriginalTotalPrice() {
        return originalTotalPrice;
    }

    public void setOriginalTotalPrice(Double originalTotalPrice) {
        this.originalTotalPrice = originalTotalPrice;
    }

    public Double getTotalSalePrice() {
        return totalSalePrice;
    }

    public void setTotalSalePrice(Double totalSalePrice) {
        this.totalSalePrice = totalSalePrice;
    }

    public LocalDateTime getSaleDate() {
        return saleDate;
    }

    public void setSaleDate(LocalDateTime saleDate) {
        this.saleDate = saleDate;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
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
