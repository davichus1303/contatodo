package com.contatodo.application.dto.response;

import com.contatodo.application.dto.ProductBranchDto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Response DTO for product data.
 */
public class ProductResponse {

    private String id;
    private String name;
    private String description;
    private List<String> unitOfMeasures;
    private List<UnitOfMeasureDetailResponse> unitOfMeasureDetails;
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
    private List<ProductBranchDto> branches;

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

    public List<UnitOfMeasureDetailResponse> getUnitOfMeasureDetails() {
        return unitOfMeasureDetails;
    }

    public void setUnitOfMeasureDetails(List<UnitOfMeasureDetailResponse> unitOfMeasureDetails) {
        this.unitOfMeasureDetails = unitOfMeasureDetails;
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

    public String getUrlPhoto() {
        return urlPhoto;
    }

    public void setUrlPhoto(String urlPhoto) {
        this.urlPhoto = urlPhoto;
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

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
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

    public List<ProductBranchDto> getBranches() {
        return branches;
    }

    public void setBranches(List<ProductBranchDto> branches) {
        this.branches = branches;
    }
}
