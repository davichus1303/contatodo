package com.contatodo.application.dto.request;

import com.contatodo.application.dto.ProductBranchDto;

import java.util.List;

/**
 * Request DTO for creating an acquisition.
 */
public class CreateAcquisitionRequest {

    private String acquisitionTypeOid;
    private String productName;
    private String description;
    private String barcode;
    private List<String> unitOfMeasures;
    private String unitOfMeasure;
    private String unitOfMeasureOid;
    private Integer packSize;
    private Integer quantity;
    private Double realCost;
    private Double unitPublicCost;
    private String supplierOid;
    private String supplierName;
    private String invoiceNumber;
    private String observations;
    private String branchOid;
    private List<ProductBranchDto> branches;

    public CreateAcquisitionRequest() {
    }

    private String companyOid;

    public String getAcquisitionTypeOid() {
        return acquisitionTypeOid;
    }

    public void setAcquisitionTypeOid(String acquisitionTypeOid) {
        this.acquisitionTypeOid = acquisitionTypeOid;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    /**
     * Gets the manufacturer barcode captured for a brand-new product.
     *
     * <p>Optional. Only applies when the acquisition creates the product;
     * ignored when the product already exists because its attributes are
     * read-only.</p>
     *
     * @return Barcode value, or null when omitted.
     */
    public String getBarcode() {
        return barcode;
    }

    /**
     * Sets the manufacturer barcode captured for a brand-new product.
     *
     * @param barcode Barcode value.
     */
    public void setBarcode(String barcode) {
        this.barcode = barcode;
    }

    /**
     * Gets the units of measure that the product can use.
     *
     * <p>Required when the acquisition creates a new product. Ignored when
     * the product already exists; the product keeps its stored units.</p>
     *
     * @return Unit of measure identifiers, or null when omitted.
     */
    public List<String> getUnitOfMeasures() {
        return unitOfMeasures;
    }

    /**
     * Sets the units of measure that the product can use.
     *
     * @param unitOfMeasures Unit of measure identifiers.
     */
    public void setUnitOfMeasures(List<String> unitOfMeasures) {
        this.unitOfMeasures = unitOfMeasures;
    }

    /**
     * Gets the unit of measure in which the acquisition was registered.
     *
     * <p>Required for every acquisition, whether it affects inventory or not.</p>
     *
     * @return Acquisition unit of measure identifier.
     */
    public String getUnitOfMeasure() {
        return unitOfMeasure;
    }

    /**
     * Sets the unit of measure in which the acquisition was registered.
     *
     * @param unitOfMeasure Acquisition unit of measure identifier.
     */
    public void setUnitOfMeasure(String unitOfMeasure) {
        this.unitOfMeasure = unitOfMeasure;
    }

    /**
     * Gets the identifier of the unit of measure acquired for the inventory.
     *
     * <p>Optional. When omitted, {@link #getUnitOfMeasure()} is used as the
     * acquisition unit of measure identifier.</p>
     *
     * @return Unit of measure identifier, or null when omitted.
     */
    public String getUnitOfMeasureOid() {
        return unitOfMeasureOid;
    }

    /**
     * Sets the identifier of the unit of measure acquired for the inventory.
     *
     * @param unitOfMeasureOid Unit of measure identifier.
     */
    public void setUnitOfMeasureOid(String unitOfMeasureOid) {
        this.unitOfMeasureOid = unitOfMeasureOid;
    }

    /**
     * Gets the number of base units contained in one acquired pack.
     *
     * @return Pack size, or null when the acquisition is not expressed in packs.
     */
    public Integer getPackSize() {
        return packSize;
    }

    /**
     * Sets the number of base units contained in one acquired pack.
     *
     * @param packSize Pack size.
     */
    public void setPackSize(Integer packSize) {
        this.packSize = packSize;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public Double getRealCost() {
        return realCost;
    }

    public void setRealCost(Double realCost) {
        this.realCost = realCost;
    }

    public Double getUnitPublicCost() {
        return unitPublicCost;
    }

    public void setUnitPublicCost(Double unitPublicCost) {
        this.unitPublicCost = unitPublicCost;
    }

    public String getSupplierOid() {
        return supplierOid;
    }

    public void setSupplierOid(String supplierOid) {
        this.supplierOid = supplierOid;
    }

    public String getSupplierName() {
        return supplierName;
    }

    public void setSupplierName(String supplierName) {
        this.supplierName = supplierName;
    }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public void setInvoiceNumber(String invoiceNumber) {
        this.invoiceNumber = invoiceNumber;
    }

    public String getObservations() {
        return observations;
    }

    public void setObservations(String observations) {
        this.observations = observations;
    }

    /**
     * Gets the branch the acquired quantity is assigned to.
     *
     * <p>Optional. When present, the acquired base quantity is also added to
     * that branch of the product, keeping the sum of the branch quantities
     * equal to the product stock.</p>
     *
     * @return Branch identifier, or null when omitted.
     */
    public String getBranchOid() {
        return branchOid;
    }

    /**
     * Sets the branch the acquired quantity is assigned to.
     *
     * @param branchOid Branch identifier.
     */
    public void setBranchOid(String branchOid) {
        this.branchOid = branchOid;
    }

    /**
     * Gets the branch distribution of the acquired quantity.
     *
     * <p>Optional. When present, each entry assigns part of the acquired
     * quantity to a branch; quantities are expressed in the acquisition unit
     * and their sum must equal {@link #getQuantity()}. The acquired base
     * quantity is then added to every listed branch of the product, keeping
     * the sum of the branch quantities equal to the product stock. Only
     * applies to inventory-affecting acquisitions.</p>
     *
     * @return Branch assignments, or null when omitted.
     */
    public List<ProductBranchDto> getBranches() {
        return branches;
    }

    /**
     * Sets the branch distribution of the acquired quantity.
     *
     * @param branches Branch assignments.
     */
    public void setBranches(List<ProductBranchDto> branches) {
        this.branches = branches;
    }

    /**
     * Gets the company the record is being created for.
     *
     * <p>Optional. When omitted, the company is taken from the session token. When the
     * token carries no company, this value is used instead, and is left null when neither
     * is available.</p>
     *
     * @return Requested company identifier, or null.
     */
    public String getCompanyOid() {
        return companyOid;
    }

    /**
     * Sets the company the record is being created for.
     *
     * @param companyOid Requested company identifier.
     */
    public void setCompanyOid(String companyOid) {
        this.companyOid = companyOid;
    }
}
