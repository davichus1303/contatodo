package com.contatodo.application.dto.response;

import java.util.List;

/**
 * Response DTO for a product line belonging to a sale.
 *
 * <p>{@code promotions} carries the active deals of the product at read time,
 * joined like an inner join: only lines whose product has one or more active
 * promotions include them; the rest get an empty list.</p>
 */
public class SaleProductResponse {

    private String productOid;
    private String productName;
    private Integer quantity;
    private String unitOfMeasureOid;
    private String unitOfMeasureName;
    private String unitOfMeasureAbbrev;
    private Double partialPrice;
    private List<DealResponse> promotions;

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

    public List<DealResponse> getPromotions() {
        return promotions;
    }

    public void setPromotions(List<DealResponse> promotions) {
        this.promotions = promotions;
    }
}
