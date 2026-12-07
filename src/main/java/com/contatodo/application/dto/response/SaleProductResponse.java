package com.contatodo.application.dto.response;

/**
 * Response DTO for a product line belonging to a sale.
 */
public class SaleProductResponse {

    private String productOid;
    private String productName;
    private Integer quantity;
    private String unitOfMeasureOid;
    private String unitOfMeasureName;
    private String unitOfMeasureAbbrev;
    private Double partialPrice;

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

    public String getUnitOfMeasureName() {
        return unitOfMeasureName;
    }

    public void setUnitOfMeasureName(String unitOfMeasureName) {
        this.unitOfMeasureName = unitOfMeasureName;
    }

    public String getUnitOfMeasureAbbrev() {
        return unitOfMeasureAbbrev;
    }

    public void setUnitOfMeasureAbbrev(String unitOfMeasureAbbrev) {
        this.unitOfMeasureAbbrev = unitOfMeasureAbbrev;
    }

    public Double getPartialPrice() {
        return partialPrice;
    }

    public void setPartialPrice(Double partialPrice) {
        this.partialPrice = partialPrice;
    }
}
