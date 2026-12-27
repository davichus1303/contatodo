package com.contatodo.application.services;

import com.contatodo.application.cache.CompanyCacheKey;
import com.contatodo.application.cache.ReadThroughCache;
import com.contatodo.application.dto.BranchStockTransfer;
import com.contatodo.application.dto.ProductBranchDto;
import com.contatodo.application.dto.request.CreateProductRequest;
import com.contatodo.application.dto.request.UpdateProductRequest;
import com.contatodo.application.dto.response.PageResponse;
import com.contatodo.application.dto.response.ProductResponse;
import com.contatodo.application.mapper.ProductMapper;
import com.contatodo.application.port.AuthenticatedUserProvider;
import com.contatodo.application.port.CompanyContextProvider;
import com.contatodo.application.port.ModulePermissionChecker;
import com.contatodo.application.validators.ProductValidator;
import com.contatodo.application.validators.UnitOfMeasureValidator;
import com.contatodo.domain.entities.Branch;
import com.contatodo.domain.entities.Product;
import com.contatodo.domain.entities.UnitOfMeasure;
import com.contatodo.domain.entities.User;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.model.ModulePermissionAction;
import com.contatodo.domain.model.PageResult;
import com.contatodo.domain.model.ProductBranch;
import com.contatodo.domain.repositories.BranchRepository;
import com.contatodo.domain.repositories.ProductRepository;
import com.contatodo.domain.repositories.UnitOfMeasureRepository;
import com.contatodo.domain.repositories.UserRepository;
import com.contatodo.shared.constants.ModuleConstants;
import com.contatodo.shared.constants.ProductConstants;
import com.contatodo.shared.constants.ResponseConstants;
import com.contatodo.shared.exceptions.InvalidRequestException;
import com.contatodo.shared.exceptions.ResourceNotFoundException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Service containing product business logic.
 */
@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final UnitOfMeasureRepository unitOfMeasureRepository;
    private final BranchRepository branchRepository;
    private final UnitOfMeasureValidator unitOfMeasureValidator;
    private final ProductValidator productValidator;
    private final ProductMapper productMapper;
    private final AuthenticatedUserProvider authenticatedUserProvider;
    private final CompanyContextProvider companyContextProvider;
    private final CompanyService companyService;
    private final ReadThroughCache readThroughCache;
    private final ModulePermissionChecker modulePermissionChecker;

    /**
     * Creates a product service.
     *
     * @param productRepository Product repository port.
     * @param userRepository User repository port.
     * @param unitOfMeasureRepository Unit of measure repository port.
     * @param branchRepository Branch repository port.
     * @param unitOfMeasureValidator Unit of measure validator.
     * @param productValidator Product validator.
     * @param productMapper Product mapper.
     * @param authenticatedUserProvider Authenticated user provider.
     * @param companyContextProvider Company context provider used to resolve the session branch.
     * @param companyService Company service used to resolve the owning company.
     * @param readThroughCache Cache used by the paginated reads.
     * @param modulePermissionChecker Module permission checker.
     */
    public ProductService(
            ProductRepository productRepository,
            UserRepository userRepository,
            UnitOfMeasureRepository unitOfMeasureRepository,
            BranchRepository branchRepository,
            UnitOfMeasureValidator unitOfMeasureValidator,
            ProductValidator productValidator,
            ProductMapper productMapper,
            AuthenticatedUserProvider authenticatedUserProvider,
            CompanyContextProvider companyContextProvider,
            CompanyService companyService,
            ReadThroughCache readThroughCache,
            ModulePermissionChecker modulePermissionChecker
    ) {
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.unitOfMeasureRepository = unitOfMeasureRepository;
        this.branchRepository = branchRepository;
        this.unitOfMeasureValidator = unitOfMeasureValidator;
        this.productValidator = productValidator;
        this.productMapper = productMapper;
        this.authenticatedUserProvider = authenticatedUserProvider;
        this.companyContextProvider = companyContextProvider;
        this.companyService = companyService;
        this.readThroughCache = readThroughCache;
        this.modulePermissionChecker = modulePermissionChecker;
    }

    /**
     * Creates a new product with auto-incremented code.
     *
     * @param request Create product request.
     * @return Created product response.
     */
    public ProductResponse createProduct(CreateProductRequest request) {
        modulePermissionChecker.requirePermission(ModuleConstants.PRODUCTS_LINK, ModulePermissionAction.CREATE);

        productValidator.validateCreateRequest(request);

        String userEmail = authenticatedUserProvider.getCurrentUserEmail();
        String userOid = userRepository.findByEmail(userEmail)
                .map(User::getId)
                .orElseThrow(() -> new ResourceNotFoundException(ProductConstants.USER_NOT_FOUND));

        String nextCode = generateNextCode();
        CompanyOid companyOid = companyService.resolveCompanyOid(request.getCompanyOid());
        unitOfMeasureValidator.validateExist(companyOid, request.getUnitOfMeasures());
        validateBarcodeAvailable(companyOid, request.getBarcode(), null);
        List<ProductBranch> branches = resolveBranches(companyOid, request.getBranches(), request.getStock());
        Product product = productMapper.toEntity(request, nextCode, userOid, companyOid, branches);

        Product savedProduct = productRepository.save(product);
        evictProductViews(companyOid);
        return productMapper.toResponse(savedProduct);
    }

    /**
     * Updates an existing product.
     *
     * @param id Product identifier.
     * @param request Update product request.
     * @return Updated product response.
     */
    public ProductResponse updateProduct(String id, UpdateProductRequest request) {
        modulePermissionChecker.requirePermission(ModuleConstants.PRODUCTS_LINK, ModulePermissionAction.UPDATE);

        productValidator.validateUpdateRequest(request);

        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ProductConstants.PRODUCT_NOT_FOUND));

        unitOfMeasureValidator.validateExist(product.getCompanyOid(), request.getUnitOfMeasures());
        validateBarcodeAvailable(product.getCompanyOid(), request.getBarcode(), product.getId());

        Integer effectiveStock = request.getStock() != null ? request.getStock() : product.getStock();
        List<ProductBranch> branches = request.getBranches() != null
                ? resolveBranches(product.getCompanyOid(), request.getBranches(), effectiveStock)
                : null;

        Product updatedProduct = productRepository.save(
                productMapper.applyUpdate(product, request, authenticatedUserProvider.getCurrentUserOid(), branches)
        );
        evictProductViews(product.getCompanyOid());
        return productMapper.toResponse(updatedProduct);
    }

    /**
     * Retrieves all products.
     *
     * @return List of product responses.
     */
    public List<ProductResponse> getAllProducts(String requestedCompanyOid) {
        modulePermissionChecker.requirePermission(ModuleConstants.PRODUCTS_LINK, ModulePermissionAction.VIEW);

        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        return productMapper.toResponseList(productRepository.findAll(companyOid));
    }

    /**
     * Retrieves a page of products with an optional name filter and sorting.
     *
     * <p>The page index must be zero or greater and the size must stay within
     * the configured bounds. {@code sortBy} accepts only the whitelisted fields
     * and {@code sortDirection} only {@code asc} or {@code desc}; invalid
     * values are rejected instead of silently ignored. Identical reads are
     * served from the cache until a product is written or the hourly expiry is
     * reached.</p>
     *
     * @param requestedCompanyOid Company requested by the caller, may be null.
     * @param name Optional name fragment to filter by.
     * @param sortBy Sort field: {@code name}, {@code price} or {@code stock}.
     * @param sortDirection Sort direction: {@code asc} or {@code desc}.
     * @param page Zero-based page index.
     * @param size Page size.
     * @return Page of product responses with the pagination metadata.
     */
    public PageResponse<ProductResponse> getProductsPage(
            String requestedCompanyOid,
            String name,
            String sortBy,
            String sortDirection,
            int page,
            int size
    ) {
        modulePermissionChecker.requirePermission(ModuleConstants.PRODUCTS_LINK, ModulePermissionAction.VIEW);

        validatePageParams(page, size, sortBy, sortDirection);
        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        boolean ascending = !ProductConstants.PRODUCT_SORT_DIRECTION_DESC.equalsIgnoreCase(sortDirection);
        String normalizedName = normalizeNameFilter(name);
        String normalizedSortBy = normalizeSortBy(sortBy);
        CompanyCacheKey key = CompanyCacheKey.of(
                companyOid.value(),
                normalizedName,
                normalizedSortBy,
                ascending,
                page,
                size
        );

        return readThroughCache.get(ProductConstants.CACHE_PRODUCTS_PAGE, key, () -> {
            PageResult<Product> result = productRepository.findPage(
                    companyOid,
                    normalizedName,
                    normalizedSortBy,
                    ascending,
                    page,
                    size
            );

            return new PageResponse<>(
                    productMapper.toResponseList(result.items()),
                    result.page(),
                    result.size(),
                    result.totalElements(),
                    result.totalPages()
            );
        });
    }

    /**
     * Invalidates the cached product list of a company.
     *
     * @param companyOid Owning company of the written product, may be null.
     */
    private void evictProductViews(CompanyOid companyOid) {
        readThroughCache.evictCompany(
                ProductConstants.CACHE_PRODUCTS_PAGE,
                companyOid != null ? companyOid.value() : null
        );
    }

    /**
     * Normalizes the optional name filter so equivalent filters share the same
     * cache entry; the repository matches the term ignoring case.
     *
     * @param name Product name fragment, may be null.
     * @return Trimmed lowercase fragment, empty when absent.
     */
    private String normalizeNameFilter(String name) {
        return name == null ? "" : name.trim().toLowerCase();
    }

    /**
     * Validates the pagination and sorting parameters of the products page.
     *
     * @param page Zero-based page index.
     * @param size Page size.
     * @param sortBy Sort field.
     * @param sortDirection Sort direction.
     */
    private void validatePageParams(int page, int size, String sortBy, String sortDirection) {
        List<String> errors = new ArrayList<>();
        if (page < 0 || size < 1 || size > ProductConstants.PRODUCT_PAGE_MAX_SIZE) {
            errors.add(ProductConstants.PRODUCT_PAGE_INVALID);
        }
        if (sortBy != null && !isAllowedSortBy(sortBy)) {
            errors.add(ProductConstants.PRODUCT_SORT_INVALID);
        }
        if (sortDirection != null
                && !ProductConstants.PRODUCT_SORT_DIRECTION_ASC.equalsIgnoreCase(sortDirection)
                && !ProductConstants.PRODUCT_SORT_DIRECTION_DESC.equalsIgnoreCase(sortDirection)) {
            errors.add(ProductConstants.PRODUCT_SORT_INVALID);
        }
        if (!errors.isEmpty()) {
            throw new InvalidRequestException(ResponseConstants.VALIDATION_ERROR_MESSAGE, errors);
        }
    }

    /**
     * Checks whether a sort field is part of the products page whitelist.
     *
     * @param sortBy Sort field supplied by the caller.
     * @return True when the field is allowed.
     */
    private boolean isAllowedSortBy(String sortBy) {
        return ProductConstants.PRODUCT_SORT_NAME.equalsIgnoreCase(sortBy)
                || ProductConstants.PRODUCT_SORT_PRICE.equalsIgnoreCase(sortBy)
                || ProductConstants.PRODUCT_SORT_STOCK.equalsIgnoreCase(sortBy);
    }

    /**
     * Normalizes the sort field to its canonical lowercase value.
     *
     * @param sortBy Sort field supplied by the caller, may be null.
     * @return Canonical sort field, {@code name} when absent.
     */
    private String normalizeSortBy(String sortBy) {
        if (sortBy == null) {
            return ProductConstants.PRODUCT_SORT_NAME;
        }
        return sortBy.toLowerCase();
    }

    /**
     * Retrieves a product by code for operational lookups (sales, transfers).
     *
     * <p>Available to any authenticated session of the company without catalog
     * permissions. The catalog list/page reads remain protected separately.
     * Sales passes {@code onlyWithStock = true} so products with zero stock are
     * never offered for sale.</p>
     *
     * @param requestedCompanyOid Company requested by the caller, may be null.
     * @param requestedBranchOid Branch requested by the caller, may be null.
     * @param code Product code.
     * @param onlyWithStock Whether to exclude products without stock greater than zero.
     * @return Product response.
     */
    public ProductResponse getProductByCode(
            String requestedCompanyOid, String requestedBranchOid, String code, boolean onlyWithStock) {
        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        Product product = productRepository.findByCode(
                        companyOid, code, resolveBranchFilter(requestedBranchOid), onlyWithStock)
                .orElseThrow(() -> new ResourceNotFoundException(ProductConstants.PRODUCT_NOT_FOUND));
        return productMapper.toResponse(product);
    }

    /**
     * Retrieves a product by barcode for operational lookups (sales, transfers).
     *
     * <p>Available to any authenticated session of the company without catalog
     * permissions. The catalog list/page reads remain protected separately.
     * Sales passes {@code onlyWithStock = true} so products with zero stock are
     * never offered for sale.</p>
     *
     * @param requestedCompanyOid Company requested by the caller, may be null.
     * @param requestedBranchOid Branch requested by the caller, may be null.
     * @param barcode Manufacturer barcode.
     * @param onlyWithStock Whether to exclude products without stock greater than zero.
     * @return Product response.
     */
    public ProductResponse getProductByBarcode(
            String requestedCompanyOid, String requestedBranchOid, String barcode, boolean onlyWithStock) {
        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        String normalizedBarcode = normalizeBarcode(barcode);
        Optional<Product> product = normalizedBarcode == null
                ? Optional.empty()
                : productRepository.findByBarcode(
                        companyOid, normalizedBarcode, resolveBranchFilter(requestedBranchOid), onlyWithStock);
        return product
                .map(productMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(ProductConstants.PRODUCT_NOT_FOUND));
    }

    /**
     * Retrieves products by name for operational lookups (sales, transfers).
     *
     * <p>Available to any authenticated session of the company without catalog
     * permissions. The catalog list/page reads remain protected separately.
     * Sales passes {@code onlyWithStock = true} so products with zero stock are
     * never offered for sale.</p>
     *
     * @param requestedCompanyOid Company requested by the caller, may be null.
     * @param requestedBranchOid Branch requested by the caller, may be null.
     * @param name Product name.
     * @param limit Maximum number of results, {@code null} returns every match.
     * @param onlyWithStock Whether to exclude products without stock greater than zero.
     * @return List of product responses.
     */
    public List<ProductResponse> getProductsByName(
            String requestedCompanyOid,
            String requestedBranchOid,
            String name,
            Integer limit,
            boolean onlyWithStock
    ) {
        validateNameSearchLimit(limit);
        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        return productMapper.toResponseList(productRepository.findByName(
                companyOid, name, limit, resolveBranchFilter(requestedBranchOid), onlyWithStock));
    }

    /**
     * Resolves the branch that scopes product availability.
     *
     * <p>The branch supplied in the request wins; when it is absent the branch
     * carried by the session token is used. With neither source the search is
     * not branch-filtered.</p>
     *
     * @param requestedBranchOid Branch identifier supplied in the request, may be null or blank.
     * @return Branch identifier to filter by, or {@code null} for no filter.
     */
    private String resolveBranchFilter(String requestedBranchOid) {
        if (requestedBranchOid != null && !requestedBranchOid.isBlank()) {
            return requestedBranchOid;
        }
        return companyContextProvider.currentBranchOid().orElse(null);
    }

    /**
     * Validates the optional result limit of the name search.
     *
     * @param limit Maximum number of results supplied by the caller, may be null.
     */
    private void validateNameSearchLimit(Integer limit) {
        if (limit != null && (limit < 1 || limit > ProductConstants.PRODUCT_NAME_SEARCH_MAX_LIMIT)) {
            throw new InvalidRequestException(
                    ResponseConstants.VALIDATION_ERROR_MESSAGE,
                    List.of(ProductConstants.PRODUCT_NAME_SEARCH_LIMIT_INVALID));
        }
    }

    /**
     * Retrieves available products with stock greater than 0.
     *
     * <p>The response joins each product with the active units of measure of
     * its company, returning the identifier, name and pack flag of the matched
     * units.</p>
     *
     * @return List of product responses.
     */
    public List<ProductResponse> getAvailableProducts(String requestedCompanyOid) {
        modulePermissionChecker.requirePermission(ModuleConstants.PRODUCTS_LINK, ModulePermissionAction.VIEW);

        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        List<Product> products = productRepository.findByStockGreaterThan(companyOid, 0);
        return productMapper.toResponseListWithUnitOfMeasureDetails(
                products,
                loadUnitsOfMeasure(companyOid, products)
        );
    }

    /**
     * Loads the active units of measure referenced by the given products.
     *
     * @param companyOid Owning company identifier.
     * @param products Products whose unit identifiers must be resolved.
     * @return Referenced units of measure keyed by identifier.
     */
    private Map<String, UnitOfMeasure> loadUnitsOfMeasure(CompanyOid companyOid, List<Product> products) {
        Set<String> referencedOids = products.stream()
                .flatMap(product -> product.getUnitOfMeasures().stream())
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (referencedOids.isEmpty()) {
            return Map.of();
        }
        return unitOfMeasureRepository.findActiveByCompany(companyOid).stream()
                .filter(unit -> referencedOids.contains(unit.getId()))
                .collect(Collectors.toMap(UnitOfMeasure::getId, Function.identity(), (first, second) -> first));
    }

    /**
     * Checks whether the company has products without branch assignments.
     *
     * <p>Used by the branch creation flow to decide whether the transfer option
     * should be shown.</p>
     *
     * @param requestedCompanyOid Company requested by the caller, may be null.
     * @return {@code true} when at least one product has no branch assignments.
     */
    public boolean hasProductOutOfBranch(String requestedCompanyOid) {
        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        return productRepository.existsByCompanyWithoutBranches(companyOid);
    }

    /**
     * Transfers existing company products to a newly created branch.
     *
     * <p>Only products that do not have branch assignments are updated: the new
     * branch is added with quantity equal to the product stock (or 0 when the
     * stock is null). Products that already have branch assignments are left
     * unchanged to preserve stock/branch consistency.</p>
     *
     * @param companyOid Owning company identifier.
     * @param branch Newly created branch.
     */
    public void transferProductsToNewBranch(CompanyOid companyOid, Branch branch) {
        List<Product> products = productRepository.findAll(companyOid);
        List<Product> productsToUpdate = products.stream()
                .filter(product -> product.getBranches() == null || product.getBranches().isEmpty())
                .map(product -> addBranchToProduct(product, branch))
                .toList();
        if (productsToUpdate.isEmpty()) {
            return;
        }
        updateProducts(productsToUpdate);
        evictProductViews(companyOid);
    }

    /**
     * Updates products in chunks of 10.
     *
     * @param products Products to update.
     */
    public void updateProducts(List<Product> products) {
        if (products == null || products.isEmpty()) {
            return;
        }
        final int chunkSize = 10;
        for (int i = 0; i < products.size(); i += chunkSize) {
            int end = Math.min(i + chunkSize, products.size());
            productRepository.saveAll(new ArrayList<>(products.subList(i, end)));
        }
    }

    /**
     * Creates a new product instance with the given branch assignment added.
     *
     * @param product Existing product without branch assignments.
     * @param branch Branch to assign.
     * @return Product with the new branch assignment.
     */
    private Product addBranchToProduct(Product product, Branch branch) {
        int quantity = product.getStock() != null ? Math.max(0, product.getStock()) : 0;
        ProductBranch branchAssignment = new ProductBranch(branch.getId(), branch.getName(), quantity);
        return Product.builder()
                .id(product.getId())
                .name(product.getName())
                .description(product.getDescription())
                .unitOfMeasures(product.getUnitOfMeasures())
                .packSize(product.getPackSize())
                .stock(product.getStock())
                .code(product.getCode())
                .barcode(product.getBarcode())
                .realCost(product.getRealCost())
                .unitRealCost(product.getUnitRealCost())
                .unitPublicCost(product.getUnitPublicCost())
                .urlPhoto(product.getUrlPhoto())
                .isActive(product.getIsActive())
                .byUserOid(product.getByUserOid())
                .updatedByUserOid(product.getUpdatedByUserOid())
                .companyOid(product.getCompanyOid())
                .branches(List.of(branchAssignment))
                .createdDate(product.getCreatedDate())
                .updatedDate(java.time.LocalDateTime.now())
                .version(product.getVersion())
                .build();
    }

    /**
     * Generates the next product code.
     *
     * @return Next product code.
     */
    private String generateNextCode() {
        return productRepository.findTopByOrderByCodeDesc()
                .map(product -> {
                    try {
                        int currentCode = Integer.parseInt(product.getCode());
                        return String.valueOf(currentCode + 1);
                    } catch (NumberFormatException exception) {
                        return "1";
                    }
                })
                .orElse("1");
    }

    /**
     * Ensures the barcode is not already used by another product of the company.
     *
     * <p>Absent or blank barcodes are allowed and never collide. During an
     * update the current product may keep its own barcode.</p>
     *
     * @param companyOid Owning company.
     * @param barcode Barcode supplied in the request.
     * @param currentProductId Identifier of the product being updated, null on creation.
     */
    private void validateBarcodeAvailable(CompanyOid companyOid, String barcode, String currentProductId) {
        String normalizedBarcode = normalizeBarcode(barcode);
        if (normalizedBarcode == null) {
            return;
        }
        boolean usedByAnotherProduct = productRepository.findByBarcode(companyOid, normalizedBarcode, null, false)
                .filter(product -> currentProductId == null || !currentProductId.equals(product.getId()))
                .isPresent();
        if (usedByAnotherProduct) {
            throw new InvalidRequestException(
                    ResponseConstants.VALIDATION_ERROR_MESSAGE,
                    List.of(ProductConstants.PRODUCT_BARCODE_ALREADY_EXISTS)
            );
        }
    }

    /**
     * Resolves and validates the branch assignments supplied in a product request.
     *
     * <p>Absent branches are allowed so legacy products keep working. When
     * branches are supplied, every branch must exist in the company catalog,
     * must not be deleted and must be active. The branch name is taken from the
     * catalog and the declared stock must equal the sum of the branch
     * quantities.</p>
     *
     * @param companyOid Owning company identifier.
     * @param requestedBranches Branch assignments supplied in the request, may be null.
     * @param stock Stock declared for the product, may be null.
     * @return Resolved branch assignments, empty when the request omits them.
     * @throws InvalidRequestException when a branch cannot be resolved or the quantities do not add up to the stock.
     */
    private List<ProductBranch> resolveBranches(
            CompanyOid companyOid,
            List<ProductBranchDto> requestedBranches,
            Integer stock
    ) {
        if (requestedBranches == null) {
            return List.of();
        }
        List<String> errors = new ArrayList<>();
        List<ProductBranch> resolvedBranches = new ArrayList<>();
        for (ProductBranchDto requestedBranch : requestedBranches) {
            resolveBranch(companyOid, requestedBranch)
                    .ifPresentOrElse(
                            resolvedBranches::add,
                            () -> errors.add(ProductConstants.PRODUCT_BRANCH_NOT_FOUND
                                    + ": " + requestedBranch.getBranchOid())
                    );
        }
        if (errors.isEmpty()) {
            int branchTotal = resolvedBranches.stream()
                    .mapToInt(ProductBranch::quantity)
                    .sum();
            if (stock == null || branchTotal != stock) {
                errors.add(ProductConstants.PRODUCT_BRANCH_STOCK_MISMATCH);
            }
        }
        if (!errors.isEmpty()) {
            throw new InvalidRequestException(ResponseConstants.VALIDATION_ERROR_MESSAGE, errors);
        }
        return resolvedBranches;
    }

    /**
     * Resolves a single branch assignment against the branch catalog.
     *
     * @param companyOid Owning company identifier.
     * @param requestedBranch Branch assignment supplied in the request.
     * @return Resolved branch assignment, empty when the branch is missing, deleted or inactive.
     */
    private Optional<ProductBranch> resolveBranch(CompanyOid companyOid, ProductBranchDto requestedBranch) {
        return branchRepository.findNotDeletedByCompanyAndOid(companyOid, requestedBranch.getBranchOid())
                .filter(branch -> Boolean.TRUE.equals(branch.getIsActive()))
                .map(branch -> new ProductBranch(
                        branch.getId(),
                        branch.getName(),
                        requestedBranch.getQuantity()
                ));
    }

    /**
     * Applies a batch of branch stock transfers to the products of a company.
     *
     * <p>Every instruction is resolved in memory first: each product is loaded
     * once, all of its movements are applied through the domain transition and
     * only then are the updated products persisted, so a failing instruction
     * never leaves a partially moved batch behind. The aggregate stock is not
     * altered because the quantity only moves between branches.</p>
     *
     * @param companyOid Owning company identifier.
     * @param transfers Stock movements to apply, in base units.
     * @return Products with the applied movements.
     * @throws ResourceNotFoundException when a product does not exist in the company.
     */
    public List<Product> transferBranchStock(CompanyOid companyOid, List<BranchStockTransfer> transfers) {
        Map<String, List<BranchStockTransfer>> transfersByProduct = groupByProduct(transfers);
        Map<String, Product> productsByOid = findProductsByOid(companyOid, transfersByProduct.keySet());
        Map<String, Product> updatedByOid = new LinkedHashMap<>();
        for (Map.Entry<String, List<BranchStockTransfer>> entry : transfersByProduct.entrySet()) {
            Product product = productsByOid.get(entry.getKey());
            if (product == null) {
                throw new ResourceNotFoundException(ProductConstants.PRODUCT_NOT_FOUND);
            }
            Product updated = product;
            for (BranchStockTransfer transfer : entry.getValue()) {
                updated = updated.transferBranchQuantity(
                        transfer.originBranchOid(),
                        transfer.destinationBranchOid(),
                        transfer.quantity(),
                        transfer.destinationBranchName()
                );
            }
            updatedByOid.put(entry.getKey(), updated);
        }
        List<Product> updatedProducts = List.copyOf(updatedByOid.values());
        updatedProducts.forEach(productRepository::save);
        evictProductViews(companyOid);
        return updatedProducts;
    }

    /**
     * Reverts a batch of branch stock transfers for the products of a company.
     *
     * <p>Used when a transfer is deleted or edited: the origin branch is
     * credited back and the destination branch is debited, restoring the
     * quantities the products had before the transfer. Products that no
     * longer exist are skipped so the historical record can still be
     * removed.</p>
     *
     * @param companyOid Owning company identifier.
     * @param transfers Stock movements to revert, in base units.
     * @return Products whose branch quantities were reverted.
     */
    public List<Product> revertBranchStock(CompanyOid companyOid, List<BranchStockTransfer> transfers) {
        Map<String, List<BranchStockTransfer>> transfersByProduct = groupByProduct(transfers);
        Map<String, Product> productsByOid = findProductsByOid(companyOid, transfersByProduct.keySet());
        Map<String, Product> updatedByOid = new LinkedHashMap<>();
        for (Map.Entry<String, List<BranchStockTransfer>> entry : transfersByProduct.entrySet()) {
            Product product = productsByOid.get(entry.getKey());
            if (product == null) {
                continue;
            }
            Product updated = product;
            for (BranchStockTransfer transfer : entry.getValue()) {
                updated = updated.revertBranchTransfer(
                        transfer.originBranchOid(),
                        transfer.destinationBranchOid(),
                        transfer.quantity(),
                        transfer.originBranchName()
                );
            }
            updatedByOid.put(entry.getKey(), updated);
        }
        List<Product> updatedProducts = List.copyOf(updatedByOid.values());
        updatedProducts.forEach(productRepository::save);
        evictProductViews(companyOid);
        return updatedProducts;
    }

    /**
     * Groups stock transfer instructions by product identifier preserving order.
     *
     * @param transfers Stock movements to group.
     * @return Movements keyed by product identifier.
     */
    private Map<String, List<BranchStockTransfer>> groupByProduct(List<BranchStockTransfer> transfers) {
        Map<String, List<BranchStockTransfer>> transfersByProduct = new LinkedHashMap<>();
        for (BranchStockTransfer transfer : transfers) {
            transfersByProduct
                    .computeIfAbsent(transfer.productOid(), oid -> new ArrayList<>())
                    .add(transfer);
        }
        return transfersByProduct;
    }

    /**
     * Loads the referenced products of a company in a single query.
     *
     * @param companyOid Owning company identifier.
     * @param productOids Product identifiers to resolve.
     * @return Products found inside the company keyed by identifier.
     */
    private Map<String, Product> findProductsByOid(CompanyOid companyOid, Set<String> productOids) {
        if (productOids.isEmpty()) {
            return Map.of();
        }
        return productRepository.findByIds(companyOid, productOids).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity(), (first, second) -> first));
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
}
