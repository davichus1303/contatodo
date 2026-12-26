package com.contatodo.domain.entities;

import com.contatodo.domain.exception.InvalidEntityStateException;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.model.Money;
import com.contatodo.domain.model.ProductBranch;
import com.contatodo.shared.constants.ProductConstants;
import com.contatodo.shared.constants.SaleConstants;
import com.contatodo.shared.exceptions.InsufficientStockException;
import com.contatodo.shared.utils.EntityValidation;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Domain entity representing a product.
 *
 * <p>Instances are immutable; every state change is expressed as an
 * intentional domain transition that returns a new instance. Construction
 * is only possible through {@link Builder#build()}, which guarantees the
 * entity never exists in an invalid state.</p>
 */
public final class Product {

    private final String id;
    private final String name;
    private final String description;
    private final List<String> unitOfMeasures;
    private final Integer packSize;
    private final Integer stock;
    private final String code;
    private final String barcode;
    private final Double realCost;
    private final Double unitRealCost;
    private final Double unitPublicCost;
    private final String urlPhoto;
    private final Boolean isActive;
    private final String byUserOid;
    private final String updatedByUserOid;
    private final CompanyOid companyOid;
    private final List<ProductBranch> branches;
    private final LocalDateTime createdDate;
    private final LocalDateTime updatedDate;
    private final Long version;

    /**
     * Creates a product from its builder.
     *
     * @param builder Source builder with all values set.
     */
    private Product(Builder builder) {
        this.id = builder.id;
        this.name = builder.name;
        this.description = builder.description;
        this.unitOfMeasures = builder.unitOfMeasures == null ? List.of() : List.copyOf(builder.unitOfMeasures);
        this.packSize = builder.packSize;
        this.stock = builder.stock;
        this.code = builder.code;
        this.barcode = normalizeBarcode(builder.barcode);
        this.realCost = builder.realCost;
        this.unitRealCost = builder.unitRealCost;
        this.unitPublicCost = builder.unitPublicCost;
        this.urlPhoto = builder.urlPhoto;
        this.isActive = builder.isActive;
        this.byUserOid = builder.byUserOid;
        this.updatedByUserOid = builder.updatedByUserOid;
        this.companyOid = builder.companyOid;
        this.branches = builder.branches == null ? List.of() : List.copyOf(builder.branches);
        this.createdDate = builder.createdDate;
        this.updatedDate = builder.updatedDate;
        this.version = builder.version;
    }

    /**
     * Creates a new empty builder.
     *
     * @return Product builder.
     */
    public static Builder builder() {
        return new Builder();
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    /**
     * Gets the identifiers of the units of measure in which the product can be sold.
     *
     * @return Unmodifiable list of unit of measure identifiers.
     */
    public List<String> getUnitOfMeasures() {
        return unitOfMeasures;
    }

    /**
     * Gets the number of base units contained in one pack or presentation.
     *
     * @return Pack size, or null when the product is not sold by packs.
     */
    public Integer getPackSize() {
        return packSize;
    }

    public Integer getStock() {
        return stock;
    }

    public String getCode() {
        return code;
    }

    /**
     * Gets the manufacturer barcode (EAN, UPC or Code 128) of the product.
     *
     * @return Normalized barcode, or null when the product has no barcode.
     */
    public String getBarcode() {
        return barcode;
    }

    public Double getRealCost() {
        return realCost;
    }

    public Double getUnitRealCost() {
        return unitRealCost;
    }

    public Double getUnitPublicCost() {
        return unitPublicCost;
    }

    public String getUrlPhoto() {
        return urlPhoto;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public String getByUserOid() {
        return byUserOid;
    }

    public String getUpdatedByUserOid() {
        return updatedByUserOid;
    }

    public CompanyOid getCompanyOid() {
        return companyOid;
    }

    /**
     * Gets the quantity of the product stored in each branch.
     *
     * <p>Legacy products without branches expose an empty list. Sales and
     * acquisitions update the aggregate stock without altering these
     * quantities.</p>
     *
     * @return Unmodifiable list of branch assignments.
     */
    public List<ProductBranch> getBranches() {
        return branches;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public LocalDateTime getUpdatedDate() {
        return updatedDate;
    }

    /**
     * Gets the optimistic locking version carried by the persistence layer.
     *
     * @return Version value, or null for products never persisted.
     */
    public Long getVersion() {
        return version;
    }

    /**
     * Decreases stock by the sold quantity, enforcing availability rules.
     *
     * @param quantity Quantity to subtract.
     * @return New product instance with updated stock and timestamp.
     * @throws InsufficientStockException if the product has no stock or it is lower than requested.
     */
    public Product decreaseStock(Integer quantity) {
        if (stock == null || stock <= 0) {
            throw new InsufficientStockException(SaleConstants.PRODUCT_OUT_OF_STOCK);
        }
        if (stock < quantity) {
            throw new InsufficientStockException(SaleConstants.INSUFFICIENT_STOCK);
        }
        return copyWith(stock - quantity, LocalDateTime.now());
    }

    /**
     * Decreases the aggregate stock and the quantity stored in a branch.
     *
     * <p>The branch is optional: when no branch identifier is supplied the
     * product only loses aggregate stock, preserving the pre-existing sale
     * behavior. When it is supplied, the product must be assigned to at least
     * one branch and the requested branch must be one of them, so the branch
     * quantity can never be altered for a product that does not track it.</p>
     *
     * @param quantity Quantity to subtract.
     * @param branchOid Branch to subtract from, ignored when null or blank.
     * @return New product instance with updated stock, branch quantity and timestamp.
     * @throws InsufficientStockException if the aggregate stock or the branch quantity is lower than requested.
     * @throws InvalidEntityStateException if the product has no branches or is not assigned to the requested branch.
     */
    public Product decreaseStock(Integer quantity, String branchOid) {
        return decreaseStock(quantity).decreaseBranchQuantity(branchOid, quantity);
    }

    /**
     * Decreases the quantity of the product stored in a single branch.
     *
     * <p>A null or blank branch identifier leaves the product untouched. A
     * product without branches, or without the requested branch, is rejected
     * before its branch quantities are altered.</p>
     *
     * @param branchOid Branch to subtract from, ignored when null or blank.
     * @param quantity Quantity to subtract.
     * @return New product instance with the updated branch quantity and timestamp.
     * @throws InsufficientStockException if the branch quantity is lower than requested.
     * @throws InvalidEntityStateException if the product has no branches or is not assigned to the requested branch.
     */
    public Product decreaseBranchQuantity(String branchOid, Integer quantity) {
        if (branchOid == null || branchOid.isBlank()) {
            return this;
        }
        if (branches.isEmpty()) {
            throw new InvalidEntityStateException(SaleConstants.PRODUCT_WITHOUT_BRANCHES);
        }
        List<ProductBranch> updatedBranches = new ArrayList<>(branches.size());
        boolean found = false;
        for (ProductBranch branch : branches) {
            if (branch.branchOid().equals(branchOid)) {
                found = true;
                if (branch.quantity() < quantity) {
                    throw new InsufficientStockException(SaleConstants.INSUFFICIENT_BRANCH_STOCK);
                }
                updatedBranches.add(new ProductBranch(
                        branch.branchOid(),
                        branch.branchName(),
                        branch.quantity() - quantity
                ));
            } else {
                updatedBranches.add(branch);
            }
        }
        if (!found) {
            throw new InvalidEntityStateException(SaleConstants.PRODUCT_BRANCH_NOT_ASSIGNED);
        }
        Builder builder = copyBase();
        builder.branches = updatedBranches;
        builder.updatedDate = LocalDateTime.now();
        return new Product(builder);
    }

    /**
     * Increases stock by the acquired quantity.
     *
     * @param quantity Quantity to add.
     * @return New product instance with updated stock and timestamp.
     */
    public Product replenish(Integer quantity) {
        int current = stock != null ? stock : 0;
        return copyWith(current + quantity, LocalDateTime.now());
    }

    /**
     * Increases the aggregate stock distributing the acquired quantity across
     * the given branches.
     *
     * <p>The branch assignments are optional: when the list is empty the
     * product only gains aggregate stock, preserving the pre-existing
     * acquisition behavior. When it is supplied, the product's current stock
     * must equal the sum of its branch quantities, keeping the branch
     * breakdown authoritative. Every addition is summed into the matching
     * branch, or appended as a new branch assignment when the product is not
     * yet assigned to it; additions to the same branch are merged.</p>
     *
     * @param additions Branch quantities to add, expressed in base units.
     * @return New product instance with updated stock, branch quantities and timestamp.
     * @throws InvalidEntityStateException if the current stock does not equal the sum of the branch quantities.
     */
    public Product replenishBranches(List<ProductBranch> additions) {
        int currentStock = stock != null ? stock : 0;
        int branchTotal = branches.stream()
                .mapToInt(ProductBranch::quantity)
                .sum();
        if (branchTotal != currentStock) {
            throw new InvalidEntityStateException(ProductConstants.PRODUCT_BRANCH_STOCK_MISMATCH);
        }
        Map<String, ProductBranch> updatedByOid = new LinkedHashMap<>();
        for (ProductBranch branch : branches) {
            updatedByOid.put(branch.branchOid(), branch);
        }
        int addedQuantity = 0;
        for (ProductBranch addition : additions) {
            addedQuantity += addition.quantity();
            ProductBranch existing = updatedByOid.get(addition.branchOid());
            if (existing != null) {
                updatedByOid.put(
                        addition.branchOid(),
                        new ProductBranch(
                                addition.branchOid(),
                                existing.branchName(),
                                existing.quantity() + addition.quantity()
                        )
                );
            } else {
                updatedByOid.put(addition.branchOid(), addition);
            }
        }
        Builder builder = copyBase();
        builder.stock = currentStock + addedQuantity;
        builder.branches = List.copyOf(updatedByOid.values());
        builder.updatedDate = LocalDateTime.now();
        return new Product(builder);
    }

    /**
     * Moves stock between two branches without changing the aggregate stock.
     *
     * <p>The origin branch must be assigned to the product and hold at least
     * the requested quantity. The destination branch is credited with the same
     * quantity, appending a new assignment when the product is not yet
     * assigned to it. Because the quantity only changes branch, the aggregate
     * stock and the sum of the branch quantities stay consistent.</p>
     *
     * @param originBranchOid Branch to subtract from.
     * @param destinationBranchOid Branch to credit.
     * @param quantity Quantity to move, in base units.
     * @param destinationBranchName Display name used when the destination assignment is created.
     * @return New product instance with the updated branch quantities and timestamp.
     * @throws InsufficientStockException if the origin branch quantity is lower than requested.
     * @throws InvalidEntityStateException if the product has no branches or is not assigned to the origin branch.
     */
    public Product transferBranchQuantity(
            String originBranchOid,
            String destinationBranchOid,
            Integer quantity,
            String destinationBranchName
    ) {
        return moveBranchQuantity(originBranchOid, destinationBranchOid, quantity, destinationBranchName, true);
    }

    /**
     * Reverts a previous branch transfer, restoring the historical quantities.
     *
     * <p>The origin branch is credited back with the transferred quantity,
     * appending its assignment when it is no longer present. The destination
     * branch is debited by the same quantity, never dropping below zero: when
     * the stock was already consumed elsewhere the revert restores as much as
     * is available, keeping the record as history instead of failing.</p>
     *
     * @param originBranchOid Branch that originally sent the stock.
     * @param destinationBranchOid Branch that originally received the stock.
     * @param quantity Quantity to revert, in base units.
     * @param originBranchName Display name used when the origin assignment is recreated.
     * @return New product instance with the reverted branch quantities and timestamp.
     */
    public Product revertBranchTransfer(
            String originBranchOid,
            String destinationBranchOid,
            Integer quantity,
            String originBranchName
    ) {
        return moveBranchQuantity(destinationBranchOid, originBranchOid, quantity, originBranchName, false);
    }

    /**
     * Moves stock between two branches without changing the aggregate stock.
     *
     * <p>In strict mode the source branch must be assigned and hold at least
     * the requested quantity, mirroring a forward transfer. In lenient mode
     * the debit is clamped at zero and a missing source branch is ignored, so
     * historical movements can be reverted even after the catalog changed;
     * the credited branch is appended when absent in both modes.</p>
     *
     * @param sourceBranchOid Branch to debit.
     * @param targetBranchOid Branch to credit.
     * @param quantity Quantity to move, in base units.
     * @param targetBranchName Display name used when the target assignment is created.
     * @param strict Whether the source must exist with sufficient stock.
     * @return New product instance with the updated branch quantities and timestamp.
     * @throws InsufficientStockException if strict and the source quantity is lower than requested.
     * @throws InvalidEntityStateException if strict and the product has no branches or is not assigned to the source branch.
     */
    private Product moveBranchQuantity(
            String sourceBranchOid,
            String targetBranchOid,
            Integer quantity,
            String targetBranchName,
            boolean strict
    ) {
        if (branches.isEmpty()) {
            if (strict) {
                throw new InvalidEntityStateException(SaleConstants.PRODUCT_WITHOUT_BRANCHES);
            }
            return this;
        }
        List<ProductBranch> updatedBranches = new ArrayList<>(branches.size() + 1);
        boolean sourceFound = false;
        boolean targetFound = false;
        for (ProductBranch branch : branches) {
            if (branch.branchOid().equals(sourceBranchOid)) {
                sourceFound = true;
                int remaining = strict
                        ? requireSufficientBranchStock(branch, quantity)
                        : Math.max(0, branch.quantity() - quantity);
                updatedBranches.add(new ProductBranch(
                        branch.branchOid(),
                        branch.branchName(),
                        remaining
                ));
            } else if (branch.branchOid().equals(targetBranchOid)) {
                targetFound = true;
                updatedBranches.add(new ProductBranch(
                        branch.branchOid(),
                        branch.branchName(),
                        branch.quantity() + quantity
                ));
            } else {
                updatedBranches.add(branch);
            }
        }
        if (strict && !sourceFound) {
            throw new InvalidEntityStateException(SaleConstants.PRODUCT_BRANCH_NOT_ASSIGNED);
        }
        if (!targetFound) {
            updatedBranches.add(new ProductBranch(targetBranchOid, targetBranchName, quantity));
        }
        Builder builder = copyBase();
        builder.branches = List.copyOf(updatedBranches);
        builder.updatedDate = LocalDateTime.now();
        return new Product(builder);
    }

    /**
     * Validates that a branch holds enough stock and returns the remaining quantity.
     *
     * @param branch Branch assignment to debit.
     * @param quantity Quantity to subtract.
     * @return Remaining branch quantity.
     * @throws InsufficientStockException if the branch quantity is lower than requested.
     */
    private int requireSufficientBranchStock(ProductBranch branch, Integer quantity) {
        if (branch.quantity() < quantity) {
            throw new InsufficientStockException(SaleConstants.INSUFFICIENT_BRANCH_STOCK);
        }
        return branch.quantity() - quantity;
    }

    /**
     * Updates the public sale price of the product.
     *
     * @param unitPublicCost New unit public cost.
     * @return New product instance with updated cost and timestamp.
     */
    public Product withUnitPublicCost(Double unitPublicCost) {
        Builder builder = copyBase();
        builder.unitPublicCost = unitPublicCost;
        builder.updatedDate = LocalDateTime.now();
        return new Product(builder);
    }

    /**
     * Updates the pack size of the product.
     *
     * @param packSize Number of base units contained in one pack, ignored when null.
     * @return New product instance with updated pack size and timestamp.
     */
    public Product withPackSize(Integer packSize) {
        if (packSize == null) {
            return this;
        }
        Builder builder = copyBase();
        builder.packSize = packSize;
        builder.updatedDate = LocalDateTime.now();
        return new Product(builder);
    }

    /**
     * Associates units of measure with the product.
     *
     * <p>Products created before the unit of measure catalog existed may not
     * declare any unit. The inventory flow uses this method to persist the
     * unit selected by an acquisition without altering the rest of the
     * product. An empty list is ignored so the operation stays idempotent.</p>
     *
     * @param unitOfMeasures Unit of measure identifiers, ignored when null or empty.
     * @return New product instance with updated units and timestamp.
     */
    public Product withUnitOfMeasures(List<String> unitOfMeasures) {
        if (unitOfMeasures == null || unitOfMeasures.isEmpty()) {
            return this;
        }
        Builder builder = copyBase();
        builder.unitOfMeasures = unitOfMeasures;
        builder.updatedDate = LocalDateTime.now();
        return new Product(builder);
    }

    /**
     * Replaces the manufacturer barcode of the product.
     *
     * @param barcode Barcode value, normalized by the constructor; null clears it.
     * @return New product instance with the replaced barcode and timestamp.
     */
    public Product withBarcode(String barcode) {
        Builder builder = copyBase();
        builder.barcode = barcode;
        builder.updatedDate = LocalDateTime.now();
        return new Product(builder);
    }

    /**
     * Replaces the declared units of measure unconditionally.
     *
     * <p>Unlike {@link #withUnitOfMeasures(List)}, an empty result is applied
     * so callers can prune every stale reference; a null input clears the
     * list.</p>
     *
     * @param unitOfMeasures Unit of measure identifiers, may be null or empty.
     * @return New product instance with the replaced units and timestamp.
     */
    public Product replaceUnitOfMeasures(List<String> unitOfMeasures) {
        Builder builder = copyBase();
        builder.unitOfMeasures = unitOfMeasures == null ? List.of() : unitOfMeasures;
        builder.updatedDate = LocalDateTime.now();
        return new Product(builder);
    }

    /**
     * Recalculates costs using a new weighted average real unit cost.
     *
     * <p>The total real cost becomes the average multiplied by current
     * stock, keeping both figures consistent.</p>
     *
     * @param averageUnitRealCost Weighted average unit real cost.
     * @return New product instance with recalculated costs.
     */
    public Product withAverageUnitRealCost(Double averageUnitRealCost) {
        int effectiveStock = stock != null ? stock : 0;
        double totalRealCost = Money.of(averageUnitRealCost).multiply(effectiveStock).toDouble();
        Builder builder = copyBase();
        builder.unitRealCost = averageUnitRealCost;
        builder.realCost = totalRealCost;
        builder.updatedDate = LocalDateTime.now();
        return new Product(builder);
    }

    /**
     * Copies all fields applying a new stock value.
     *
     * @param newStock Updated stock.
     * @param now Update timestamp.
     * @return New product instance.
     */
    private Product copyWith(int newStock, LocalDateTime now) {
        Builder builder = copyBase();
        builder.stock = newStock;
        builder.updatedDate = now;
        return new Product(builder);
    }

    /**
     * Creates a builder preloaded with the current state.
     *
     * @return Preloaded builder.
     */
    private Builder copyBase() {
        return builder()
                .id(id)
                .name(name)
                .description(description)
                .unitOfMeasures(unitOfMeasures)
                .packSize(packSize)
                .stock(stock)
                .code(code)
                .barcode(barcode)
                .realCost(realCost)
                .unitRealCost(unitRealCost)
                .unitPublicCost(unitPublicCost)
                .urlPhoto(urlPhoto)
                .isActive(isActive)
                .byUserOid(byUserOid)
                .updatedByUserOid(updatedByUserOid)
                .companyOid(companyOid)
                .branches(branches)
                .createdDate(createdDate)
                .updatedDate(updatedDate)
                .version(version);
    }

    /**
     * Fluent builder for {@link Product} with invariant validation.
     */
    public static class Builder {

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
        private CompanyOid companyOid;
        private List<ProductBranch> branches;
        private LocalDateTime createdDate;
        private LocalDateTime updatedDate;
        private Long version;

        /**
         * Sets the identifier.
         *
         * @param id Identifier.
         * @return This builder.
         */
        public Builder id(String id) {
            this.id = id;
            return this;
        }

        /**
         * Sets the name.
         *
         * @param name Name.
         * @return This builder.
         */
        public Builder name(String name) {
            this.name = name;
            return this;
        }

        /**
         * Sets the description.
         *
         * @param description Description.
         * @return This builder.
         */
        public Builder description(String description) {
            this.description = description;
            return this;
        }

        /**
         * Sets the identifiers of the units of measure in which the product can be sold.
         *
         * @param unitOfMeasures Unit of measure identifiers.
         * @return This builder.
         */
        public Builder unitOfMeasures(List<String> unitOfMeasures) {
            this.unitOfMeasures = unitOfMeasures;
            return this;
        }

        /**
         * Sets the number of base units contained in one pack or presentation.
         *
         * @param packSize Pack size.
         * @return This builder.
         */
        public Builder packSize(Integer packSize) {
            this.packSize = packSize;
            return this;
        }

        /**
         * Sets the stock quantity.
         *
         * @param stock Stock quantity.
         * @return This builder.
         */
        public Builder stock(Integer stock) {
            this.stock = stock;
            return this;
        }

        /**
         * Sets the product code.
         *
         * @param code Code.
         * @return This builder.
         */
        public Builder code(String code) {
            this.code = code;
            return this;
        }

        /**
         * Sets the manufacturer barcode.
         *
         * @param barcode Barcode value, or null when the product has no barcode.
         * @return This builder.
         */
        public Builder barcode(String barcode) {
            this.barcode = barcode;
            return this;
        }

        /**
         * Sets the total real cost.
         *
         * @param realCost Total real cost.
         * @return This builder.
         */
        public Builder realCost(Double realCost) {
            this.realCost = realCost;
            return this;
        }

        /**
         * Sets the unit real cost.
         *
         * @param unitRealCost Unit real cost.
         * @return This builder.
         */
        public Builder unitRealCost(Double unitRealCost) {
            this.unitRealCost = unitRealCost;
            return this;
        }

        /**
         * Sets the unit public cost.
         *
         * @param unitPublicCost Unit public cost.
         * @return This builder.
         */
        public Builder unitPublicCost(Double unitPublicCost) {
            this.unitPublicCost = unitPublicCost;
            return this;
        }

        /**
         * Sets the photo URL.
         *
         * @param urlPhoto Photo URL.
         * @return This builder.
         */
        public Builder urlPhoto(String urlPhoto) {
            this.urlPhoto = urlPhoto;
            return this;
        }

        /**
         * Sets the active flag.
         *
         * @param isActive Active flag.
         * @return This builder.
         */
        public Builder isActive(Boolean isActive) {
            this.isActive = isActive;
            return this;
        }

        /**
         * Sets the owning user identifier.
         *
         * @param byUserOid User identifier.
         * @return This builder.
         */
        public Builder byUserOid(String byUserOid) {
            this.byUserOid = byUserOid;
            return this;
        }

        /**
         * Sets the identifier of the user that last updated the entity.
         *
         * @param updatedByUserOid Last updater identifier.
         * @return This builder.
         */
        public Builder updatedByUserOid(String updatedByUserOid) {
            this.updatedByUserOid = updatedByUserOid;
            return this;
        }

        /**
         * Sets the owning company identifier.
         *
         * @param companyOid Company identifier.
         * @return This builder.
         */
        public Builder companyOid(CompanyOid companyOid) {
            this.companyOid = companyOid;
            return this;
        }

        /**
         * Sets the quantity of the product stored in each branch.
         *
         * @param branches Branch assignments.
         * @return This builder.
         */
        public Builder branches(List<ProductBranch> branches) {
            this.branches = branches;
            return this;
        }

        /**
         * Sets the creation date.
         *
         * @param createdDate Creation date.
         * @return This builder.
         */
        public Builder createdDate(LocalDateTime createdDate) {
            this.createdDate = createdDate;
            return this;
        }

        /**
         * Sets the last update date.
         *
         * @param updatedDate Update date.
         * @return This builder.
         */
        public Builder updatedDate(LocalDateTime updatedDate) {
            this.updatedDate = updatedDate;
            return this;
        }

        /**
         * Sets the optimistic locking version.
         *
         * @param version Version value.
         * @return This builder.
         */
        public Builder version(Long version) {
            this.version = version;
            return this;
        }

        /**
         * Builds the product validating its invariants.
         *
         * @return Immutable product.
         * @throws com.contatodo.domain.exception.InvalidEntityStateException if mandatory fields are missing or amounts are negative.
         */
        public Product build() {
            EntityValidation.requireNotBlank(name, ProductConstants.PRODUCT_NAME_REQUIRED);
            EntityValidation.requireNonNegative(stock, ProductConstants.PRODUCT_STOCK_INVALID);
            EntityValidation.requireNonNegative(realCost, ProductConstants.PRODUCT_COST_INVALID + " (total)");
            EntityValidation.requireNonNegative(unitRealCost, ProductConstants.PRODUCT_COST_INVALID + " (unit real)");
            EntityValidation.requireNonNegative(unitPublicCost, ProductConstants.PRODUCT_COST_INVALID + " (public)");
            if (packSize != null && packSize <= 0) {
                throw new com.contatodo.domain.exception.InvalidEntityStateException(ProductConstants.PRODUCT_PACK_SIZE_INVALID);
            }
            return new Product(this);
        }
    }

    /**
     * Trims the barcode and collapses blank values to null.
     *
     * @param barcode Raw barcode value.
     * @return Normalized barcode, or null when absent.
     */
    private static String normalizeBarcode(String barcode) {
        if (barcode == null) {
            return null;
        }
        String trimmed = barcode.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Product)) {
            return false;
        }
        Product product = (Product) other;
        return Objects.equals(id, product.id) && Objects.equals(code, product.code);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int hashCode() {
        return Objects.hash(id, code);
    }
}
