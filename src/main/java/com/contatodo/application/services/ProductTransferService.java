package com.contatodo.application.services;

import com.contatodo.application.cursor.CursorCodec;
import com.contatodo.application.cursor.CursorPageAssembler;
import com.contatodo.application.dto.BranchStockTransfer;
import com.contatodo.application.dto.request.CreateProductTransferRequest;
import com.contatodo.application.dto.request.ProductTransferItemRequest;
import com.contatodo.application.dto.request.UpdateProductTransferRequest;
import com.contatodo.application.dto.response.CursorPageResponse;
import com.contatodo.application.dto.response.ProductTransferResponse;
import com.contatodo.application.mapper.ProductTransferMapper;
import com.contatodo.application.port.AuthenticatedUserProvider;
import com.contatodo.application.port.ModulePermissionChecker;
import com.contatodo.application.validators.ProductTransferValidator;
import com.contatodo.application.validators.UnitOfMeasureValidator;
import com.contatodo.domain.entities.Branch;
import com.contatodo.domain.entities.Product;
import com.contatodo.domain.entities.ProductTransfer;
import com.contatodo.domain.entities.ProductTransferItem;
import com.contatodo.domain.entities.UnitOfMeasure;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.model.ModulePermissionAction;
import com.contatodo.domain.repositories.BranchRepository;
import com.contatodo.domain.repositories.ProductRepository;
import com.contatodo.domain.repositories.ProductTransferRepository;
import com.contatodo.shared.constants.CursorConstants;
import com.contatodo.shared.constants.ModuleConstants;
import com.contatodo.shared.constants.ProductTransferConstants;
import com.contatodo.shared.constants.ResponseConstants;
import com.contatodo.shared.constants.UnitOfMeasureConstants;
import com.contatodo.shared.exceptions.InvalidRequestException;
import com.contatodo.shared.exceptions.ResourceNotFoundException;
import com.contatodo.shared.utils.DateUtils;
import com.contatodo.shared.utils.PersistenceErrorTranslator;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Service containing product transfer business logic.
 *
 * <p>A transfer moves stock between two branches of the same company without
 * changing the aggregate stock of the product. Every write resolves the
 * owning company first: the session company wins and only a session without
 * one, such as root, falls back to the supplied company identifier.</p>
 */
@Service
public class ProductTransferService {

    private final ProductTransferRepository productTransferRepository;
    private final ProductRepository productRepository;
    private final BranchRepository branchRepository;
    private final ProductService productService;
    private final UnitOfMeasureValidator unitOfMeasureValidator;
    private final PackConversionService packConversionService;
    private final ProductTransferMapper productTransferMapper;
    private final ProductTransferValidator productTransferValidator;
    private final AuthenticatedUserProvider authenticatedUserProvider;
    private final CompanyService companyService;
    private final ModulePermissionChecker modulePermissionChecker;

    /**
     * Creates a product transfer service.
     *
     * @param productTransferRepository Product transfer repository port.
     * @param productRepository Product repository port.
     * @param branchRepository Branch repository port.
     * @param productService Product service used for the bulk stock updates.
     * @param unitOfMeasureValidator Unit of measure validator.
     * @param packConversionService Shared pack to base unit converter.
     * @param productTransferMapper Product transfer mapper.
     * @param productTransferValidator Product transfer validator.
     * @param authenticatedUserProvider Authenticated user provider.
     * @param companyService Company service used to resolve the owning company.
     * @param modulePermissionChecker Module permission checker.
     */
    public ProductTransferService(
            ProductTransferRepository productTransferRepository,
            ProductRepository productRepository,
            BranchRepository branchRepository,
            ProductService productService,
            UnitOfMeasureValidator unitOfMeasureValidator,
            PackConversionService packConversionService,
            ProductTransferMapper productTransferMapper,
            ProductTransferValidator productTransferValidator,
            AuthenticatedUserProvider authenticatedUserProvider,
            CompanyService companyService,
            ModulePermissionChecker modulePermissionChecker
    ) {
        this.productTransferRepository = productTransferRepository;
        this.productRepository = productRepository;
        this.branchRepository = branchRepository;
        this.productService = productService;
        this.unitOfMeasureValidator = unitOfMeasureValidator;
        this.packConversionService = packConversionService;
        this.productTransferMapper = productTransferMapper;
        this.productTransferValidator = productTransferValidator;
        this.authenticatedUserProvider = authenticatedUserProvider;
        this.companyService = companyService;
        this.modulePermissionChecker = modulePermissionChecker;
    }

    /**
     * Creates a new product transfer.
     *
     * <p>Every line is resolved against the product, unit of measure and
     * branch catalogs of the owning company, its quantity is converted to base
     * units and only then the branch stock is moved and the transfer is
     * persisted. The whole batch fails before any write when a product does
     * not exist, a branch cannot be used or the origin stock is insufficient.</p>
     *
     * @param request Create product transfer request.
     * @return Created product transfer response.
     */
    public ProductTransferResponse createTransfer(CreateProductTransferRequest request) {
        modulePermissionChecker.requirePermission(ModuleConstants.PRODUCT_TRANSFER_LINK, ModulePermissionAction.CREATE);
        productTransferValidator.validateCreateRequest(request);
        CompanyOid companyOid = companyService.resolveRequiredCompanyOid(request.getCompanyOid());
        String userOid = authenticatedUserProvider.getCurrentUserOid();

        PreparedTransfer prepared = prepareLines(companyOid, request.getProducts());
        productService.transferBranchStock(companyOid, prepared.stockTransfers());

        ProductTransfer transfer = ProductTransfer.register(prepared.items(), userOid, companyOid);
        ProductTransfer savedTransfer = PersistenceErrorTranslator.translate(
                () -> productTransferRepository.save(transfer), ProductTransferConstants.TRANSFER_CREATE_ERROR);
        return productTransferMapper.toResponse(savedTransfer);
    }

    /**
     * Retrieves one cursor page of non-deleted transfers of the resolved company.
     *
     * <p>Navigation is keyset based on the creation date: send back the
     * {@code nextCursor} or {@code previousCursor} of a response. Invalid
     * parameters are rejected instead of silently falling back to defaults.
     * Transfers are filtered by creation date inside the requested range; a
     * missing boundary defaults to the current day.</p>
     *
     * @param startDate First day of the creation date range, or null for today.
     * @param endDate Last day of the creation date range, or null for today.
     * @param requestedCompanyOid Company identifier supplied in the request.
     * @param sortBy Sort field, only {@code date} is allowed.
     * @param sortDirection Sort direction: {@code asc} or {@code desc}.
     * @param cursor Opaque boundary cursor, absent for the first page.
     * @param direction Navigation direction: {@code next} or {@code previous}.
     * @param size Page size.
     * @return Cursor page of product transfer responses.
     */
    public CursorPageResponse<ProductTransferResponse> getTransfersPage(
            LocalDate startDate,
            LocalDate endDate,
            String requestedCompanyOid,
            String sortBy,
            String sortDirection,
            String cursor,
            String direction,
            int size
    ) {
        modulePermissionChecker.requirePermission(ModuleConstants.PRODUCT_TRANSFER_LINK, ModulePermissionAction.VIEW);
        String normalizedDirection = CursorCodec.normalizeDirection(direction);
        validatePageParams(size, sortBy, sortDirection, normalizedDirection);
        boolean ascending = ProductTransferConstants.TRANSFER_SORT_DIRECTION_ASC.equalsIgnoreCase(sortDirection);
        boolean forward = CursorConstants.DIRECTION_NEXT.equals(normalizedDirection);
        CursorCodec.Parts cursorParts = CursorCodec.decodeRequired(cursor);
        LocalDateTime cursorDate = cursorParts != null ? CursorCodec.parseDate(cursorParts.value()) : null;
        String cursorId = cursorParts != null ? cursorParts.id() : null;

        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        LocalDate effectiveStartDate = startDate != null ? startDate : LocalDate.now();
        LocalDate effectiveEndDate = endDate != null ? endDate : LocalDate.now();
        LocalDateTime startDateTime = effectiveStartDate.atTime(0, 1);
        LocalDateTime endDateTime = DateUtils.endOfDay(effectiveEndDate);
        List<ProductTransfer> fetched = productTransferRepository.findCursorPageNotDeleted(
                companyOid,
                startDateTime,
                endDateTime,
                ascending,
                cursorDate,
                cursorId,
                size + 1,
                forward
        );
        CursorPageAssembler.Assembly<ProductTransfer> assembly = CursorPageAssembler.assemble(
                fetched,
                size,
                forward,
                cursorId != null,
                transfer -> cursorOf(transfer)
        );

        return new CursorPageResponse<>(
                assembly.content().stream().map(productTransferMapper::toResponse).toList(),
                size,
                assembly.hasNext(),
                assembly.hasPrevious(),
                assembly.nextCursor(),
                assembly.previousCursor()
        );
    }

    /**
     * Retrieves a non-deleted product transfer by identifier.
     *
     * @param productTransferOid Transfer identifier.
     * @param requestedCompanyOid Company identifier supplied in the request.
     * @return Product transfer response.
     * @throws ResourceNotFoundException when the transfer does not exist in the resolved company.
     */
    public ProductTransferResponse getTransferById(String productTransferOid, String requestedCompanyOid) {
        modulePermissionChecker.requirePermission(ModuleConstants.PRODUCT_TRANSFER_LINK, ModulePermissionAction.VIEW);
        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        ProductTransfer transfer = requireTransfer(companyOid, productTransferOid);
        return productTransferMapper.toResponse(transfer);
    }

    /**
     * Replaces the product lines of an existing transfer.
     *
     * <p>The new list is resolved and validated like on creation. Lines that
     * are no longer present are reverted from the branch stock, lines that
     * changed are reverted and applied again, and untouched lines keep their
     * stock untouched, so the final quantities match a fresh transfer without
     * duplicating movements. The creator and creation date are preserved.</p>
     *
     * @param productTransferOid Transfer identifier.
     * @param requestedCompanyOid Company identifier supplied in the request.
     * @param request Update product transfer request.
     * @return Updated product transfer response.
     */
    public ProductTransferResponse updateTransfer(
            String productTransferOid,
            String requestedCompanyOid,
            UpdateProductTransferRequest request
    ) {
        modulePermissionChecker.requirePermission(ModuleConstants.PRODUCT_TRANSFER_LINK, ModulePermissionAction.UPDATE);
        productTransferValidator.validateUpdateRequest(request);
        CompanyOid companyOid = companyService.resolveRequiredCompanyOid(requestedCompanyOid);
        ProductTransfer existing = requireTransfer(companyOid, productTransferOid);

        PreparedTransfer prepared = prepareLines(companyOid, request.getProducts());
        List<BranchStockTransfer> reverts = diffReverts(existing.getProducts(), prepared);
        List<BranchStockTransfer> applies = diffApplies(existing.getProducts(), prepared);

        if (!reverts.isEmpty()) {
            productService.revertBranchStock(companyOid, reverts);
        }
        if (!applies.isEmpty()) {
            productService.transferBranchStock(companyOid, applies);
        }

        ProductTransfer savedTransfer = PersistenceErrorTranslator.translate(
                () -> productTransferRepository.save(existing.withProducts(prepared.items())),
                ProductTransferConstants.TRANSFER_UPDATE_ERROR
        );
        return productTransferMapper.toResponse(savedTransfer);
    }

    /**
     * Logically deletes a product transfer and reverts its stock movements.
     *
     * <p>The document is kept as history with {@code isDeleted} set to true.
     * The branch stock is reverted even when a product or a branch no longer
     * exists, so the record stays consistent with what was transferred.</p>
     *
     * @param productTransferOid Transfer identifier.
     * @param requestedCompanyOid Company identifier supplied in the request.
     * @throws ResourceNotFoundException when the transfer does not exist in the resolved company.
     */
    public void deleteTransfer(String productTransferOid, String requestedCompanyOid) {
        modulePermissionChecker.requirePermission(ModuleConstants.PRODUCT_TRANSFER_LINK, ModulePermissionAction.DELETE);
        CompanyOid companyOid = companyService.resolveRequiredCompanyOid(requestedCompanyOid);
        ProductTransfer existing = requireTransfer(companyOid, productTransferOid);

        List<BranchStockTransfer> reverts = existing.getProducts().stream()
                .map(ProductTransferService::toStockTransfer)
                .toList();
        if (!reverts.isEmpty()) {
            productService.revertBranchStock(companyOid, reverts);
        }
        PersistenceErrorTranslator.translate(
                () -> productTransferRepository.save(existing.markDeleted()),
                ProductTransferConstants.TRANSFER_DELETE_ERROR);
    }

    /**
     * Resolves, converts and snapshots every requested product line.
     *
     * @param companyOid Owning company identifier.
     * @param requestedProducts Product lines supplied in the request.
     * @return Prepared transfer lines and their stock movements.
     */
    private PreparedTransfer prepareLines(CompanyOid companyOid, List<ProductTransferItemRequest> requestedProducts) {
        Map<String, Product> productsByOid = loadProductsByOid(companyOid, requestedProducts);
        Map<String, UnitOfMeasure> unitsByOid = unitOfMeasureValidator.resolveActiveByCompany(companyOid);
        Map<String, Branch> branchesByOid = loadActiveBranchesByOid(companyOid);

        List<ProductTransferItem> items = new ArrayList<>(requestedProducts.size());
        List<BranchStockTransfer> stockTransfers = new ArrayList<>(requestedProducts.size());
        for (ProductTransferItemRequest request : requestedProducts) {
            Product product = productsByOid.get(request.getProductOid());
            if (product == null) {
                throw new ResourceNotFoundException(ProductTransferConstants.PRODUCT_NOT_FOUND);
            }
            UnitOfMeasure unitOfMeasure = unitsByOid.get(request.getUnitOfMeasureOid());
            if (unitOfMeasure == null) {
                throw new InvalidRequestException(
                        ResponseConstants.VALIDATION_ERROR_MESSAGE,
                        List.of(UnitOfMeasureConstants.NOT_FOUND_ERROR + ": " + request.getUnitOfMeasureOid())
                );
            }
            Branch originBranch = requireActiveBranch(branchesByOid, request.getOriginBranchOid());
            Branch destinationBranch = requireActiveBranch(branchesByOid, request.getDestinationBranchOid());

            int baseQuantity = packConversionService.toBaseUnits(
                    request.getQuantity(),
                    unitOfMeasure.isPack(),
                    product.getPackSize(),
                    ProductTransferConstants.PACK_SIZE_REQUIRED
            );

            items.add(ProductTransferItem.builder()
                    .productOid(product.getId())
                    .productName(product.getName())
                    .quantity(baseQuantity)
                    .unitOfMeasureOid(unitOfMeasure.getId())
                    .unitName(unitOfMeasure.getName())
                    .originBranchOid(originBranch.getId())
                    .originBranchName(originBranch.getName())
                    .destinationBranchOid(destinationBranch.getId())
                    .destinationBranchName(destinationBranch.getName())
                    .build());
            stockTransfers.add(new BranchStockTransfer(
                    product.getId(),
                    originBranch.getId(),
                    destinationBranch.getId(),
                    baseQuantity,
                    originBranch.getName(),
                    destinationBranch.getName()
            ));
        }
        return new PreparedTransfer(items, stockTransfers);
    }

    /**
     * Loads every product referenced by the requested lines in a single query.
     *
     * @param companyOid Owning company identifier.
     * @param requestedProducts Product lines supplied in the request.
     * @return Referenced products keyed by identifier.
     */
    private Map<String, Product> loadProductsByOid(
            CompanyOid companyOid,
            List<ProductTransferItemRequest> requestedProducts
    ) {
        Set<String> productOids = requestedProducts.stream()
                .map(ProductTransferItemRequest::getProductOid)
                .collect(Collectors.toSet());
        return productRepository.findByIds(companyOid, productOids).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity(), (first, second) -> first));
    }

    /**
     * Loads the active branches of the company keyed by identifier.
     *
     * @param companyOid Owning company identifier.
     * @return Active branches keyed by identifier.
     */
    private Map<String, Branch> loadActiveBranchesByOid(CompanyOid companyOid) {
        return branchRepository.findActiveByCompany(companyOid).stream()
                .collect(Collectors.toMap(Branch::getId, Function.identity(), (first, second) -> first));
    }

    /**
     * Resolves a branch that can receive or send transferred stock.
     *
     * @param branchesByOid Active branches of the company keyed by identifier.
     * @param branchOid Branch identifier supplied in the request.
     * @return Resolved active branch.
     * @throws InvalidRequestException when the branch is missing, deleted or inactive.
     */
    private Branch requireActiveBranch(Map<String, Branch> branchesByOid, String branchOid) {
        Branch branch = branchesByOid.get(branchOid);
        if (branch == null) {
            throw new InvalidRequestException(
                    ResponseConstants.VALIDATION_ERROR_MESSAGE,
                    List.of(ProductTransferConstants.BRANCH_NOT_FOUND + ": " + branchOid)
            );
        }
        return branch;
    }

    /**
     * Resolves a non-deleted transfer inside the given company.
     *
     * @param companyOid Owning company identifier.
     * @param productTransferOid Transfer identifier.
     * @return Persisted transfer.
     * @throws ResourceNotFoundException when the transfer does not exist or is deleted.
     */
    private ProductTransfer requireTransfer(CompanyOid companyOid, String productTransferOid) {
        return productTransferRepository.findNotDeletedByIdAndCompany(companyOid, productTransferOid)
                .orElseThrow(() -> new ResourceNotFoundException(ProductTransferConstants.TRANSFER_NOT_FOUND));
    }

    /**
     * Computes the stored lines that must be reverted on update.
     *
     * <p>A stored line is reverted when no new line carries the same product,
     * route, unit and base quantity, so unchanged lines keep their stock
     * untouched.</p>
     *
     * @param existingItems Product lines currently stored.
     * @param prepared Newly prepared lines.
     * @return Stock movements to revert.
     */
    private List<BranchStockTransfer> diffReverts(
            List<ProductTransferItem> existingItems,
            PreparedTransfer prepared
    ) {
        Set<String> newSignatures = signaturesOf(prepared.items());
        return existingItems.stream()
                .filter(item -> !newSignatures.contains(signatureOf(item)))
                .map(ProductTransferService::toStockTransfer)
                .toList();
    }

    /**
     * Converts a stored product line into a stock movement to revert.
     *
     * @param item Stored product line.
     * @return Stock movement restoring the line quantities.
     */
    private static BranchStockTransfer toStockTransfer(ProductTransferItem item) {
        return new BranchStockTransfer(
                item.getProductOid(),
                item.getOriginBranchOid(),
                item.getDestinationBranchOid(),
                item.getQuantity(),
                item.getOriginBranchName(),
                item.getDestinationBranchName()
        );
    }

    /**
     * Computes the new lines that must be applied on update.
     *
     * @param existingItems Product lines currently stored.
     * @param prepared Newly prepared lines.
     * @return Stock movements to apply.
     */
    private List<BranchStockTransfer> diffApplies(
            List<ProductTransferItem> existingItems,
            PreparedTransfer prepared
    ) {
        Set<String> existingSignatures = signaturesOf(existingItems);
        List<BranchStockTransfer> applies = new ArrayList<>();
        for (int index = 0; index < prepared.items().size(); index++) {
            if (!existingSignatures.contains(signatureOf(prepared.items().get(index)))) {
                applies.add(prepared.stockTransfers().get(index));
            }
        }
        return applies;
    }

    /**
     * Builds the signatures of the stored product lines.
     *
     * @param items Stored product lines.
     * @return Set of line signatures.
     */
    private Set<String> signaturesOf(List<ProductTransferItem> items) {
        Set<String> signatures = new HashSet<>(items.size());
        for (ProductTransferItem item : items) {
            signatures.add(signatureOf(item));
        }
        return signatures;
    }

    /**
     * Builds the signature of a stored product line.
     *
     * @param item Stored product line.
     * @return Line signature combining product, route, unit and base quantity.
     */
    private String signatureOf(ProductTransferItem item) {
        return String.join("|",
                item.getProductOid(),
                item.getOriginBranchOid(),
                item.getDestinationBranchOid(),
                String.valueOf(item.getUnitOfMeasureOid()),
                String.valueOf(item.getQuantity()));
    }

    /**
     * Saves a transfer translating persistence failures into a formatted request
     * error handled by the global exception handler.
     *
     * @param productTransfer Transfer to save.
     * @param errorMessage Message used when the save fails.
     * @return Saved transfer.
     * @throws InvalidRequestException when the save fails.
     */
    private ProductTransfer saveTransfer(ProductTransfer productTransfer, String errorMessage) {
        try {
            return productTransferRepository.save(productTransfer);
        } catch (RuntimeException exception) {
            throw new InvalidRequestException(
                    ResponseConstants.VALIDATION_ERROR_MESSAGE,
                    List.of(errorMessage)
            );
        }
    }

    /**
     * Builds the opaque cursor of a transfer.
     *
     * @param transfer Boundary transfer.
     * @return Cursor carrying the creation date and the identifier.
     */
    private String cursorOf(ProductTransfer transfer) {
        String value = transfer.getCreatedDate() != null
                ? transfer.getCreatedDate().toString()
                : LocalDateTime.now().toString();
        return CursorCodec.encode(value, transfer.getId());
    }

    /**
     * Validates the pagination and sorting parameters of the transfers page.
     *
     * @param size Page size.
     * @param sortBy Sort field.
     * @param sortDirection Sort direction.
     * @param direction Navigation direction.
     */
    private void validatePageParams(int size, String sortBy, String sortDirection, String direction) {
        List<String> errors = new ArrayList<>();
        if (size < 1 || size > ProductTransferConstants.TRANSFER_PAGE_MAX_SIZE) {
            errors.add(ProductTransferConstants.TRANSFER_SIZE_INVALID);
        }
        if (sortBy != null
                && !ProductTransferConstants.TRANSFER_SORT_DATE.equalsIgnoreCase(sortBy)) {
            errors.add(ProductTransferConstants.TRANSFER_SORT_INVALID);
        }
        if (sortDirection != null
                && !ProductTransferConstants.TRANSFER_SORT_DIRECTION_ASC.equalsIgnoreCase(sortDirection)
                && !ProductTransferConstants.TRANSFER_SORT_DIRECTION_DESC.equalsIgnoreCase(sortDirection)) {
            errors.add(ProductTransferConstants.TRANSFER_SORT_INVALID);
        }
        if (!CursorConstants.DIRECTION_NEXT.equals(direction)
                && !CursorConstants.DIRECTION_PREVIOUS.equals(direction)) {
            errors.add(CursorConstants.DIRECTION_INVALID);
        }
        if (!errors.isEmpty()) {
            throw new InvalidRequestException(ResponseConstants.VALIDATION_ERROR_MESSAGE, errors);
        }
    }

    /**
     * Resolved transfer lines and their stock movements.
     *
     * @param items Snapshot product lines ready to persist.
     * @param stockTransfers Stock movements in base units.
     */
    private record PreparedTransfer(
            List<ProductTransferItem> items,
            List<BranchStockTransfer> stockTransfers
    ) {
    }
}
