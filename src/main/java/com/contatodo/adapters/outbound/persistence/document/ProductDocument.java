package com.contatodo.adapters.outbound.persistence.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;

/**
 * MongoDB document for products.
 *
 * <p>The barcode is unique inside a company. Products without a barcode are
 * excluded from the partial index so several of them can coexist. The product
 * page filters by company and can be sorted by name, price or stock, so each
 * sort field has its own compound index.</p>
 */
@Document(collection = "products")
@CompoundIndex(
        name = "company_barcode_unique",
        def = "{'companyOid': 1, 'barcode': 1}",
        unique = true,
        partialFilter = "{ \"barcode\": { \"$type\": \"string\" } }"
)
@CompoundIndex(
        name = "company_name",
        def = "{'companyOid': 1, 'name': 1}"
)
@CompoundIndex(
        name = "company_unit_public_cost",
        def = "{'companyOid': 1, 'unitPublicCost': 1}"
)
@CompoundIndex(
        name = "company_stock",
        def = "{'companyOid': 1, 'stock': 1}"
)
public class ProductDocument {

    @Id
    private String id;
    private String name;
    private String description;
    private List<String> unitOfMeasures;
    private Integer packSize;
    private Integer stock;
    private String code;
    private String barcode;
    private Double realCost;
    private Double unitRealCost;
    private Double unitPublicCost;
    private String urlPhoto;
    private Boolean isActive;
    private String byUserOid;
    private String updatedByUserOid;
    private String companyOid;
    private List<ProductBranchDocument> branches;
    private LocalDateTime createdDate;
    private LocalDateTime updatedDate;
    @Version
    private Long version;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<String> getUnitOfMeasures() {
        return unitOfMeasures;
    }

    public void setUnitOfMeasures(List<String> unitOfMeasures) {
        this.unitOfMeasures = unitOfMeasures;
    }

    public Integer getPackSize() {
        return packSize;
    }

    public void setPackSize(Integer packSize) {
        this.packSize = packSize;
    }

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getBarcode() {
        return barcode;
    }

    public void setBarcode(String barcode) {
        this.barcode = barcode;
    }

    public Double getRealCost() {
        return realCost;
    }

    public void setRealCost(Double realCost) {
        this.realCost = realCost;
    }

    public Double getUnitRealCost() {
        return unitRealCost;
    }

    public void setUnitRealCost(Double unitRealCost) {
        this.unitRealCost = unitRealCost;
    }

    public Double getUnitPublicCost() {
        return unitPublicCost;
    }

    public void setUnitPublicCost(Double unitPublicCost) {
        this.unitPublicCost = unitPublicCost;
    }

    public String getUrlPhoto() {
        return urlPhoto;
    }

    public void setUrlPhoto(String urlPhoto) {
        this.urlPhoto = urlPhoto;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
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

    public String getByUserOid() {
        return byUserOid;
    }

    public void setByUserOid(String byUserOid) {
        this.byUserOid = byUserOid;
    }

    public String getUpdatedByUserOid() {
        return updatedByUserOid;
    }

    public void setUpdatedByUserOid(String updatedByUserOid) {
        this.updatedByUserOid = updatedByUserOid;
    }

    public String getCompanyOid() {
        return companyOid;
    }

    public void setCompanyOid(String companyOid) {
        this.companyOid = companyOid;
    }

    public List<ProductBranchDocument> getBranches() {
        return branches;
    }

    public void setBranches(List<ProductBranchDocument> branches) {
        this.branches = branches;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }
}
