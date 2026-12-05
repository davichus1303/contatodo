package com.contatodo.application.dto.request;

/**
 * Request DTO for a product line included when creating a sale.
 */
public class CreateSaleProductRequest {

    private String productOid;
    private Integer quantity;
    private String unitOfMeasureOid;
    private Double partialPrice;

    public String getProductOid() {
        return productOid;
    }

    public void setProductOid(String productOid) {
        this.productOid = productOid;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    /**
     * Gets the unit of measure in which this product line is registered.
     *
     * @return Unit of measure identifier.
     */
    public String getUnitOfMeasureOid() {
        return unitOfMeasureOid;
    }

    /**
     * Sets the unit of measure in which this product line is registered.
     *
     * @param unitOfMeasureOid Unit of measure identifier.
     */
    public void setUnitOfMeasureOid(String unitOfMeasureOid) {
        this.unitOfMeasureOid = unitOfMeasureOid;
    }

    /**
     * Gets the agreed price for this product line.
     *
     * @return Partial sale price.
     */
    public Double getPartialPrice() {
        return partialPrice;
    }

    /**
     * Sets the agreed price for this product line.
     *
     * @param partialPrice Partial sale price.
     */
    public void setPartialPrice(Double partialPrice) {
        this.partialPrice = partialPrice;
    }
}
