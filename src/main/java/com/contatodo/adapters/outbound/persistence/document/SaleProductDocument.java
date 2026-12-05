package com.contatodo.adapters.outbound.persistence.document;

/**
 * MongoDB embedded document for a product line belonging to a sale.
 */
public class SaleProductDocument {

    private String productOid;
    private String productName;
    private Integer quantity;
    private String unitOfMeasureOid;
    private Double partialPrice;
    private Double unitRealCost;
    private Double unitPublicCost;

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

    public Double getPartialPrice() {
        return partialPrice;
    }

    public void setPartialPrice(Double partialPrice) {
        this.partialPrice = partialPrice;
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
}
