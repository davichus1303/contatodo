package com.contatodo.application.dto.request;

/**
 * Request DTO for a single product line of a branch transfer.
 *
 * <p>The name fields are optional snapshots supplied by the client; the
 * backend resolves the authoritative names from the product, unit of measure
 * and branch catalogs.</p>
 */
public class ProductTransferItemRequest {

    private String productOid;
    private String productName;
    private Integer quantity;
    private String unitOfMeasureOid;
    private String unitName;
    private String originBranchOid;
    private String originBranchName;
    private String destinationBranchOid;
    private String destinationBranchName;

    public ProductTransferItemRequest() {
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

    public String getUnitName() {
        return unitName;
    }

    public void setUnitName(String unitName) {
        this.unitName = unitName;
    }

    public String getOriginBranchOid() {
        return originBranchOid;
    }

    public void setOriginBranchOid(String originBranchOid) {
        this.originBranchOid = originBranchOid;
    }

    public String getOriginBranchName() {
        return originBranchName;
    }

    public void setOriginBranchName(String originBranchName) {
        this.originBranchName = originBranchName;
    }

    public String getDestinationBranchOid() {
        return destinationBranchOid;
    }

    public void setDestinationBranchOid(String destinationBranchOid) {
        this.destinationBranchOid = destinationBranchOid;
    }

    public String getDestinationBranchName() {
        return destinationBranchName;
    }

    public void setDestinationBranchName(String destinationBranchName) {
        this.destinationBranchName = destinationBranchName;
    }
}
