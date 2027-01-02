package com.contatodo.application.services;

import com.contatodo.application.dto.ProductBranchDto;
import com.contatodo.application.dto.request.CreateAcquisitionRequest;
import com.contatodo.application.validators.ProductValidator;
import com.contatodo.domain.entities.Acquisition;
import com.contatodo.domain.entities.Branch;
import com.contatodo.domain.entities.Product;
import com.contatodo.domain.entities.ProductCostHistory;
import com.contatodo.domain.entities.UnitOfMeasure;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.model.Money;
import com.contatodo.domain.model.ProductBranch;
import com.contatodo.domain.repositories.BranchRepository;
import com.contatodo.domain.repositories.ProductCostHistoryRepository;
import com.contatodo.domain.repositories.ProductRepository;
import com.contatodo.domain.repositories.UnitOfMeasureRepository;
import com.contatodo.shared.constants.AcquisitionConstants;
import com.contatodo.shared.constants.ProductConstants;
import com.contatodo.shared.constants.ResponseConstants;
import com.contatodo.shared.exceptions.InvalidRequestException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Applies the inventory side effects of an acquisition.
 *
 * <p>Encapsulates product creation or replenishment, weighted average cost
 * recalculation and cost history recording so the acquisition use case can
 * stay a thin orchestrator. Inventory quantities are always expressed in the
 * base unit of measure: when the acquisition is registered in a pack unit the
 * quantity is multiplied by the product pack size before touching stock.</p>
 */
@Component
public class ProductInventoryHandler {

    private static final Logger log = LoggerFactory.getLogger(ProductInventoryHandler.class);

    private final ProductRepository productRepository;
    private final ProductCostHistoryRepository productCostHistoryRepository;
    private final BranchRepository branchRepository;
    private final UnitOfMeasureRepository unitOfMeasureRepository;
    private final ProductValidator productValidator;
    private final PackConversionService packConversionService;

    /**
     * Creates an inventory handler.
     *
     * @param productRepository Product repository port.
     * @param productCostHistoryRepository Product cost history repository port.
     * @param branchRepository Branch repository port used to resolve the optional branch.
     * @param unitOfMeasureRepository Unit of measure repository port used to prune deleted units.
     * @param productValidator Product validator reused for unit of measure rules.
     * @param packConversionService Shared pack to base unit converter.
     */
    public ProductInventoryHandler(
            ProductRepository productRepository,
            ProductCostHistoryRepository productCostHistoryRepository,
            BranchRepository branchRepository,
            UnitOfMeasureRepository unitOfMeasureRepository,
            ProductValidator productValidator,
            PackConversionService packConversionService
    ) {
        this.productRepository = productRepository;
        this.productCostHistoryRepository = productCostHistoryRepository;
        this.branchRepository = branchRepository;
        this.unitOfMeasureRepository = unitOfMeasureRepository;
        this.productValidator = productValidator;
        this.packConversionService = packConversionService;
    }

    /**
     * Outcome of applying the inventory effects of one acquisition.
     *
     * @param productOid Affected or created product identifier.
     * @param productName Product name.
     * @param averageUnitRealCost Weighted average unit real cost after the acquisition.
     * @param packSize Effective pack size used to convert the acquisition.
     * @param baseQuantity Quantity added to inventory in base units.
     */
    public record InventoryOutcome(
            String productOid,
            String productName,
            Double averageUnitRealCost,
            Integer packSize,
            Integer baseQuantity
    ) {
    }

    /**
     * Creates or replenishes the acquired product and returns its identity
     * plus the recalculated weighted average unit real cost.
     *
     * @param request Create acquisition request.
     * @param userOid Owner of the product.
     * @param companyOid Owning company identifier (null for root).
     * @param isPack Whether the acquired unit of measure represents a pack.
     * @return Outcome describing the affected product.
     */
    public InventoryOutcome applyToInventory(
            CreateAcquisitionRequest request,
            String userOid,
            CompanyOid companyOid,
            boolean isPack
    ) {
        Product existingProduct = productRepository
                .findByNameAndIsActiveTrue(request.getProductName())
                .orElse(null);

        Integer effectivePackSize = resolvePackSize(request.getPackSize(), existingProduct, isPack);
        int baseQuantity = packConversionService.toBaseUnits(
                request.getQuantity(),
                isPack,
                effectivePackSize,
                AcquisitionConstants.PACK_SIZE_REQUIRED
        );
        List<ProductBranch> branchAdditions = resolveBranchAdditions(
                companyOid, request, isPack, effectivePackSize, baseQuantity);

        if (existingProduct == null) {
            productValidator.validateRequiredUnitOfMeasures(request.getUnitOfMeasures());
            return createProductFromAcquisition(
                    request, userOid, companyOid, effectivePackSize, baseQuantity, branchAdditions);
        }

        return replenishExistingProduct(
                existingProduct, request, effectivePackSize, baseQuantity, branchAdditions, companyOid);
    }

    /**
     * Resolves the branch additions applied by the acquisition.
     *
     * <p>When the request carries a branch list, every entry must reference a
     * non-deleted, active branch of the same company and its quantity —
     * expressed in the acquisition unit — is converted to base units. The
     * converted quantities must add up to the acquired base quantity so the
     * branch breakdown always matches the stock delta. When the list is
     * absent, the legacy single {@code branchOid} keeps assigning the whole
     * quantity to one branch.</p>
     *
     * @param companyOid Owning company identifier.
     * @param request Create acquisition request.
     * @param isPack Whether the acquired unit of measure represents a pack.
     * @param packSize Effective pack size used to convert the acquisition.
     * @param baseQuantity Quantity added to inventory in base units.
     * @return Branch additions in base units, empty when the request assigns none.
     * @throws InvalidRequestException when a branch cannot be resolved or the quantities do not add up.
     */
    private List<ProductBranch> resolveBranchAdditions(
            CompanyOid companyOid,
            CreateAcquisitionRequest request,
            boolean isPack,
            Integer packSize,
            int baseQuantity
    ) {
        List<ProductBranchDto> requestedBranches = request.getBranches();
        if (requestedBranches == null || requestedBranches.isEmpty()) {
            Branch legacyBranch = resolveBranch(companyOid, request.getBranchOid());
            return legacyBranch == null
                    ? List.of()
                    : List.of(new ProductBranch(legacyBranch.getId(), legacyBranch.getName(), baseQuantity));
        }

        List<ProductBranch> additions = new ArrayList<>(requestedBranches.size());
        long distributedQuantity = 0;
        for (ProductBranchDto requestedBranch : requestedBranches) {
            Branch branch = resolveRequiredBranch(companyOid, requestedBranch.getBranchOid());
            int branchBaseQuantity = packConversionService.toBaseUnits(
                    requestedBranch.getQuantity(),
                    isPack,
                    packSize,
                    AcquisitionConstants.PACK_SIZE_REQUIRED
            );
            additions.add(new ProductBranch(branch.getId(), branch.getName(), branchBaseQuantity));
            distributedQuantity += branchBaseQuantity;
        }
        if (distributedQuantity != baseQuantity) {
            throw new InvalidRequestException(
                    ResponseConstants.VALIDATION_ERROR_MESSAGE,
                    List.of(AcquisitionConstants.BRANCH_QUANTITIES_MISMATCH)
            );
        }
        return additions;
    }

    /**
     * Resolves a branch that must exist for a branch assignment.
     *
     * @param companyOid Owning company identifier.
     * @param branchOid Branch identifier supplied in the request.
     * @return Resolved branch.
     * @throws InvalidRequestException when the branch is missing, deleted or inactive.
     */
    private Branch resolveRequiredBranch(CompanyOid companyOid, String branchOid) {
        Branch branch = resolveBranch(companyOid, branchOid);
        if (branch == null) {
            throw new InvalidRequestException(
                    ResponseConstants.VALIDATION_ERROR_MESSAGE,
                    List.of(ProductConstants.PRODUCT_BRANCH_NOT_FOUND + ": " + branchOid)
            );
        }
        return branch;
    }

    /**
     * Resolves the optional branch supplied by the acquisition.
     *
     * <p>An absent branch identifier keeps the pre-existing acquisition
     * behavior. A supplied identifier must reference a non-deleted, active
     * branch of the same company.</p>
     *
     * @param companyOid Owning company identifier.
     * @param branchOid Branch identifier supplied in the request, may be null or blank.
     * @return Resolved branch, or null when the request does not assign one.
     * @throws InvalidRequestException when the branch cannot be resolved.
     */
    private Branch resolveBranch(CompanyOid companyOid, String branchOid) {
        if (branchOid == null || branchOid.isBlank()) {
            return null;
        }
        return branchRepository.findNotDeletedByCompanyAndOid(companyOid, branchOid)
                .filter(branch -> Boolean.TRUE.equals(branch.getIsActive()))
                .orElseThrow(() -> new InvalidRequestException(
                        ResponseConstants.VALIDATION_ERROR_MESSAGE,
                        List.of(ProductConstants.PRODUCT_BRANCH_NOT_FOUND + ": " + branchOid)
                ));
    }

    /**
     * Records a product cost history entry for the persisted acquisition.
     *
     * @param productOid Product identifier.
     * @param request Create acquisition request.
     * @param savedAcquisition Persisted acquisition.
     * @param outcome Inventory outcome of the acquisition.
     */
    public void recordCostHistory(
            String productOid,
            CreateAcquisitionRequest request,
            Acquisition savedAcquisition,
            InventoryOutcome outcome
    ) {
        productCostHistoryRepository.save(
                buildProductCostHistory(productOid, request, savedAcquisition, outcome)
        );
    }

    /**
     * Resolves the pack size used to convert the acquisition.
     *
     * <p>The request value wins. When it is absent and the acquisition is
     * registered in a pack unit, the current product pack size is used so an
     * acquisition of an existing product can omit it. Acquisitions in base
     * units do not snapshot a pack size they never used.</p>
     *
     * @param requestedPackSize Pack size supplied in the request.
     * @param existingProduct Existing product, or null when it does not exist.
     * @param isPack Whether the acquired unit of measure represents a pack.
     * @return Effective pack size, or null when none is available or needed.
     */
    private Integer resolvePackSize(Integer requestedPackSize, Product existingProduct, boolean isPack) {
        if (requestedPackSize != null) {
            return requestedPackSize;
        }
        if (!isPack) {
            return null;
        }
        return existingProduct != null ? existingProduct.getPackSize() : null;
    }

    /**
     * Replenishes an existing product with the acquired quantity and costs.
     *
     * @param existingProduct Product found by name and owner.
     * @param request Create acquisition request.
     * @param packSize Effective pack size used to convert the acquisition.
     * @param baseQuantity Quantity added to inventory in base units.
     * @param branchAdditions Resolved branch quantities to add, empty when omitted.
     * @param companyOid Owning company identifier used to resolve the unit catalog.
     * @return Outcome describing the updated product.
     */
    private InventoryOutcome replenishExistingProduct(
            Product existingProduct,
            CreateAcquisitionRequest request,
            Integer packSize,
            Integer baseQuantity,
            List<ProductBranch> branchAdditions,
            CompanyOid companyOid
    ) {
        Double averageUnitRealCost = calculateAverageUnitRealCostIncludingNew(
                existingProduct.getId(),
                request.getRealCost(),
                baseQuantity
        );
        Product preparedProduct = applyBarcodeUpdate(
                        syncUnitOfMeasures(existingProduct, request, companyOid), request, companyOid)
                .withPackSize(packSize);
        Product replenishedProduct = branchAdditions.isEmpty()
                ? preparedProduct.replenish(baseQuantity)
                : preparedProduct.replenishBranches(branchAdditions);
        Product updatedProduct = replenishedProduct
                .withAverageUnitRealCost(averageUnitRealCost)
                .withUnitPublicCost(request.getUnitPublicCost());
        productRepository.save(updatedProduct);

        return new InventoryOutcome(
                updatedProduct.getId(),
                updatedProduct.getName(),
                averageUnitRealCost,
                packSize,
                baseQuantity
        );
    }

    /**
     * Synchronizes the units of an existing product with the acquisition.
     *
     * <p>Declared units that no longer exist as active units of the company
     * are removed from the product. When every declared unit was removed — or
     * the product declares none — the acquisition units are associated
     * instead, so the product never keeps references to deleted units while
     * staying usable for future acquisitions.</p>
     *
     * @param existingProduct Product found by name and owner.
     * @param request Create acquisition request.
     * @param companyOid Owning company identifier used to resolve the catalog.
     * @return Product with pruned or backfilled units.
     */
    private Product syncUnitOfMeasures(
            Product existingProduct,
            CreateAcquisitionRequest request,
            CompanyOid companyOid
    ) {
        List<String> declared = existingProduct.getUnitOfMeasures();
        if (declared.isEmpty()) {
            return backfillUnitOfMeasures(existingProduct, request);
        }

        Set<String> activeOids = unitOfMeasureRepository.findActiveByCompany(companyOid).stream()
                .map(UnitOfMeasure::getId)
                .collect(Collectors.toSet());
        List<String> retained = declared.stream().filter(activeOids::contains).toList();
        if (retained.size() == declared.size()) {
            return existingProduct;
        }
        if (!retained.isEmpty()) {
            return existingProduct.replaceUnitOfMeasures(retained);
        }
        return backfillUnitOfMeasures(existingProduct.replaceUnitOfMeasures(List.of()), request);
    }

    /**
     * Applies the barcode captured by the acquisition to an existing product.
     *
     * <p>Absent, blank or unchanged barcodes leave the product untouched; a
     * new value must not collide with the barcode of another product of the
     * company.</p>
     *
     * @param product Product being replenished.
     * @param request Create acquisition request.
     * @param companyOid Owning company identifier.
     * @return Product with the updated barcode, or the same instance.
     */
    private Product applyBarcodeUpdate(
            Product product,
            CreateAcquisitionRequest request,
            CompanyOid companyOid
    ) {
        String normalizedBarcode = normalizeBarcode(request.getBarcode());
        if (normalizedBarcode == null || normalizedBarcode.equals(product.getBarcode())) {
            return product;
        }
        validateBarcodeAvailable(companyOid, normalizedBarcode, product.getId());
        return product.withBarcode(normalizedBarcode);
    }

    /**
     * Associates the acquisition units with an existing product that declares
     * none.
     *
     * <p>Products created before the unit of measure catalog existed may have
     * an empty list. When an acquisition of such a product selects a unit, the
     * association is persisted so the product catalog reflects it. Products
     * that already declare units are left untouched, which keeps every other
     * product attribute exactly as it was.</p>
     *
     * @param existingProduct Product found by name and owner.
     * @param request Create acquisition request.
     * @return Product with the units backfilled when applicable.
     */
    private Product backfillUnitOfMeasures(Product existingProduct, CreateAcquisitionRequest request) {
        if (!existingProduct.getUnitOfMeasures().isEmpty()) {
            return existingProduct;
        }

        if (request.getUnitOfMeasures() != null && !request.getUnitOfMeasures().isEmpty()) {
            return existingProduct.withUnitOfMeasures(request.getUnitOfMeasures());
        }

        String acquisitionUnitOid = resolveAcquisitionUnitOfMeasureOid(request);
        if (acquisitionUnitOid == null || acquisitionUnitOid.isBlank()) {
            return existingProduct;
        }
        return existingProduct.withUnitOfMeasures(List.of(acquisitionUnitOid));
    }

    /**
     * Resolves the unit of measure identifier of the acquisition.
     *
     * @param request Create acquisition request.
     * @return The explicit identifier, falling back to the acquisition unit.
     */
    private String resolveAcquisitionUnitOfMeasureOid(CreateAcquisitionRequest request) {
        if (request.getUnitOfMeasureOid() != null && !request.getUnitOfMeasureOid().isBlank()) {
            return request.getUnitOfMeasureOid();
        }
        return request.getUnitOfMeasure();
    }

    /**
     * Creates a brand-new product from the acquisition data.
     *
     * @param request Create acquisition request.
     * @param userOid Owner of the product.
     * @param companyOid Owning company identifier (null for root).
     * @param packSize Effective pack size used to convert the acquisition.
     * @param baseQuantity Quantity added to inventory in base units.
     * @param branchAdditions Resolved branch quantities to assign, empty when omitted.
     * @return Outcome describing the created product.
     */
    private InventoryOutcome createProductFromAcquisition(
            CreateAcquisitionRequest request,
            String userOid,
            CompanyOid companyOid,
            Integer packSize,
            Integer baseQuantity,
            List<ProductBranch> branchAdditions
    ) {
        validateBarcodeAvailable(companyOid, request.getBarcode());
        Double averageUnitRealCost = Money.of(request.getRealCost()).divide(baseQuantity).toDouble();
        Product savedProduct = productRepository.save(
                buildProduct(request, userOid, companyOid, averageUnitRealCost, packSize, baseQuantity, branchAdditions)
        );
        return new InventoryOutcome(
                savedProduct.getId(),
                savedProduct.getName(),
                averageUnitRealCost,
                packSize,
                baseQuantity
        );
    }

    /**
     * Calculates the weighted average unit real cost including a new
     * acquisition on top of all previous ones.
     *
     * <p>The cost history stores quantities in base units, so packs acquired
     * in the past are weighted correctly against the new base quantity.</p>
     *
     * @param productOid The product OID.
     * @param newRealCost The real cost of the new acquisition.
     * @param newBaseQuantity The base quantity of the new acquisition.
     * @return The weighted average unit real cost.
     */
    private Double calculateAverageUnitRealCostIncludingNew(
            String productOid,
            Double newRealCost,
            Integer newBaseQuantity
    ) {
        List<ProductCostHistory> existingHistory = productCostHistoryRepository.findByProductOid(productOid);

        Money totalCost = Money.of(newRealCost);
        int totalQuantity = newBaseQuantity;

        for (ProductCostHistory history : existingHistory) {
            if (history.getQuantity() == null || history.getQuantity() <= 0) {
                continue;
            }
            totalCost = totalCost.add(Money.of(history.getRealCost()));
            totalQuantity += history.getQuantity();
        }

        return totalCost.divide(totalQuantity).toDouble();
    }

    /**
     * Builds a new product from the acquisition request.
     *
     * @param request The acquisition request containing product information.
     * @param userOid The OID of the user creating the product.
     * @param companyOid Owning company identifier (null for root).
     * @param averageUnitRealCost Unit real cost derived from the acquisition.
     * @param packSize Effective pack size used to convert the acquisition.
     * @param baseQuantity Quantity added to inventory in base units.
     * @param branchAdditions Resolved branch quantities to assign, empty when omitted.
     * @return A new product entity ready to persist.
     */
    private Product buildProduct(
            CreateAcquisitionRequest request,
            String userOid,
            CompanyOid companyOid,
            Double averageUnitRealCost,
            Integer packSize,
            Integer baseQuantity,
            List<ProductBranch> branchAdditions
    ) {
        LocalDateTime now = LocalDateTime.now();
        return Product.builder()
                .name(request.getProductName())
                .description(request.getDescription() != null ? request.getDescription() : "")
                .unitOfMeasures(request.getUnitOfMeasures())
                .packSize(packSize)
                .stock(baseQuantity)
                .code(generateNextProductCode(companyOid))
                .barcode(request.getBarcode())
                .realCost(request.getRealCost())
                .unitRealCost(averageUnitRealCost)
                .unitPublicCost(request.getUnitPublicCost())
                .isActive(true)
                .byUserOid(userOid)
                .companyOid(companyOid)
                .branches(branchAdditions)
                .createdDate(now)
                .updatedDate(now)
                .build();
    }

    /**
     * Ensures the barcode captured for a new product is not already used by
     * another product of the company.
     *
     * <p>Absent or blank barcodes are allowed and never collide.</p>
     *
     * @param companyOid Owning company identifier.
     * @param barcode Barcode supplied in the request, may be null.
     */
    private void validateBarcodeAvailable(CompanyOid companyOid, String barcode) {
        validateBarcodeAvailable(companyOid, barcode, null);
    }

    /**
     * Ensures the barcode is not already used by another product of the
     * company, optionally excluding the product being updated.
     *
     * @param companyOid Owning company identifier.
     * @param barcode Barcode supplied in the request, may be null.
     * @param excludedProductOid Product allowed to keep the barcode, may be null.
     */
    private void validateBarcodeAvailable(
            CompanyOid companyOid,
            String barcode,
            String excludedProductOid
    ) {
        String normalizedBarcode = normalizeBarcode(barcode);
        if (normalizedBarcode == null) {
            return;
        }
        Optional<Product> barcodeOwner = productRepository
                .findByBarcode(companyOid, normalizedBarcode, null, false);
        boolean usedByAnotherProduct = barcodeOwner
                .map(owner -> !owner.getId().equals(excludedProductOid))
                .orElse(false);
        if (usedByAnotherProduct) {
            throw new InvalidRequestException(
                    ResponseConstants.VALIDATION_ERROR_MESSAGE,
                    List.of(ProductConstants.PRODUCT_BARCODE_ALREADY_EXISTS)
            );
        }
    }

    /**
     * Trims the barcode and collapses blank values to null.
     *
     * @param barcode Raw barcode value.
     * @return Normalized barcode, or null when absent.
     */
    private String normalizeBarcode(String barcode) {
        if (barcode == null) {
            return null;
        }
        String trimmed = barcode.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    /**
     * Builds a product cost history entry for the acquisition.
     *
     * @param productOid Product OID.
     * @param request Acquisition request.
     * @param savedAcquisition Persisted acquisition.
     * @param outcome Inventory outcome of the acquisition.
     * @return A new history entry ready to persist.
     */
    private ProductCostHistory buildProductCostHistory(
            String productOid,
            CreateAcquisitionRequest request,
            Acquisition savedAcquisition,
            InventoryOutcome outcome
    ) {
        String unitOfMeasureOid = savedAcquisition.getUnitOfMeasureOid() != null
                ? savedAcquisition.getUnitOfMeasureOid()
                : savedAcquisition.getUnitOfMeasure();
        return ProductCostHistory.builder()
                .productOid(productOid)
                .acquisitionOid(savedAcquisition.getId())
                .unitOfMeasureOid(unitOfMeasureOid)
                .packSize(outcome.packSize())
                .quantity(outcome.baseQuantity())
                .remainingQuantity(outcome.baseQuantity())
                .realCost(request.getRealCost())
                .unitRealCost(outcome.averageUnitRealCost())
                .unitPublicCostAtPurchase(request.getUnitPublicCost())
                .acquisitionDate(savedAcquisition.getAcquisitionDate())
                .byUserOid(savedAcquisition.getByUserOid())
                .companyOid(savedAcquisition.getCompanyOid())
                .createdDate(LocalDateTime.now())
                .build();
    }

    /**
     * Generates the next sequential product code scanning existing codes.
     *
     * @return Next product code.
     */
    private String generateNextProductCode(CompanyOid companyOid) {
        int maxCode = productRepository.findAll(companyOid).stream()
                .map(Product::getCode)
                .mapToInt(ProductInventoryHandler::parseNumericCode)
                .max()
                .orElse(0);
        return String.valueOf(maxCode + 1);
    }

    /**
     * Parses a numeric product code ignoring malformed values.
     *
     * @param code Product code.
     * @return Parsed numeric code, or zero when it cannot be parsed.
     */
    private static int parseNumericCode(String code) {
        try {
            return Integer.parseInt(code);
        } catch (NumberFormatException exception) {
            log.warn("Ignoring malformed product code: {}", code);
            return 0;
        }
    }
}
