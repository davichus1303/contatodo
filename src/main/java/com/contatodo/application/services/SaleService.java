package com.contatodo.application.services;

import com.contatodo.application.cache.CompanyCacheKey;
import com.contatodo.application.cache.ReadThroughCache;
import com.contatodo.application.cursor.CursorCodec;
import com.contatodo.application.cursor.CursorPageAssembler;
import com.contatodo.application.dto.request.CreateSalePaymentMethodRequest;
import com.contatodo.application.dto.request.CreateSaleProductRequest;
import com.contatodo.application.dto.request.CreateSaleRequest;
import com.contatodo.application.dto.response.CursorPageResponse;
import com.contatodo.application.dto.response.DealResponse;
import com.contatodo.application.dto.response.SaleHistorySummaryResponse;
import com.contatodo.application.dto.response.SaleResponse;
import com.contatodo.application.mapper.DealMapper;
import com.contatodo.application.mapper.SaleMapper;
import com.contatodo.application.port.AuthenticatedUserProvider;
import com.contatodo.application.port.CompanyContextProvider;
import com.contatodo.application.port.ModulePermissionChecker;
import com.contatodo.application.validators.SaleValidator;
import com.contatodo.application.validators.UnitOfMeasureValidator;
import com.contatodo.domain.entities.Deal;
import com.contatodo.domain.entities.Expense;
import com.contatodo.domain.entities.Product;
import com.contatodo.domain.entities.Sale;
import com.contatodo.domain.entities.SalePaymentMethod;
import com.contatodo.domain.entities.SaleProduct;
import com.contatodo.domain.entities.UnitOfMeasure;
import com.contatodo.domain.entities.User;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.model.ModulePermissionAction;
import com.contatodo.domain.model.Money;
import com.contatodo.domain.model.SaleBranchFilter;
import com.contatodo.domain.repositories.DealRepository;
import com.contatodo.domain.repositories.ExpenseRepository;
import com.contatodo.domain.repositories.ProductRepository;
import com.contatodo.domain.repositories.SaleRepository;
import com.contatodo.domain.repositories.UnitOfMeasureRepository;
import com.contatodo.domain.repositories.UserRepository;
import com.contatodo.shared.constants.CursorConstants;
import com.contatodo.shared.constants.ModuleConstants;
import com.contatodo.shared.constants.SaleConstants;
import com.contatodo.shared.constants.ProductConstants;
import com.contatodo.shared.constants.ResponseConstants;
import com.contatodo.shared.exceptions.AccessDeniedException;
import com.contatodo.shared.exceptions.InvalidRequestException;
import com.contatodo.shared.exceptions.ResourceNotFoundException;
import com.contatodo.shared.utils.DateUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Use case service containing sale business logic.
 */
@Service
public class SaleService {

    private final SaleRepository saleRepository;
    private final ExpenseRepository expenseRepository;
    private final ProductRepository productRepository;
    private final DealRepository dealRepository;
    private final UserRepository userRepository;
    private final SaleValidator saleValidator;
    private final UnitOfMeasureValidator unitOfMeasureValidator;
    private final UnitOfMeasureRepository unitOfMeasureRepository;
    private final PackConversionService packConversionService;
    private final SaleMapper saleMapper;
    private final DealMapper dealMapper;
    private final AuthenticatedUserProvider authenticatedUserProvider;
    private final CompanyService companyService;
    private final CompanyContextProvider companyContextProvider;
    private final ReadThroughCache readThroughCache;
    private final ModulePermissionChecker modulePermissionChecker;

    /**
     * Creates a sale service.
     *
     * @param saleRepository Sale repository port.
     * @param expenseRepository Expense repository port used by the history summary.
     * @param productRepository Product repository port.
     * @param dealRepository Deal repository port used to join promotions on reads.
     * @param userRepository User repository port.
     * @param saleValidator Sale validator.
     * @param unitOfMeasureValidator Unit of measure validator.
     * @param unitOfMeasureRepository Unit of measure repository used to join names on reads.
     * @param packConversionService Shared pack to base unit converter.
     * @param saleMapper Sale mapper.
     * @param dealMapper Deal mapper used to join promotions on reads.
     * @param authenticatedUserProvider Authenticated user provider.
     * @param companyService Company service used to resolve the owning company.
     * @param companyContextProvider Session context provider used to validate the sale branch.
     * @param readThroughCache Cache used by the paginated reads and the summary.
     * @param modulePermissionChecker Module permission checker.
     */
    public SaleService(
            SaleRepository saleRepository,
            ExpenseRepository expenseRepository,
            ProductRepository productRepository,
            DealRepository dealRepository,
            UserRepository userRepository,
            SaleValidator saleValidator,
            UnitOfMeasureValidator unitOfMeasureValidator,
            UnitOfMeasureRepository unitOfMeasureRepository,
            PackConversionService packConversionService,
            SaleMapper saleMapper,
            DealMapper dealMapper,
            AuthenticatedUserProvider authenticatedUserProvider,
            CompanyService companyService,
            CompanyContextProvider companyContextProvider,
            ReadThroughCache readThroughCache,
            ModulePermissionChecker modulePermissionChecker
    ) {
        this.saleRepository = saleRepository;
        this.expenseRepository = expenseRepository;
        this.productRepository = productRepository;
        this.dealRepository = dealRepository;
        this.userRepository = userRepository;
        this.saleValidator = saleValidator;
        this.unitOfMeasureValidator = unitOfMeasureValidator;
        this.unitOfMeasureRepository = unitOfMeasureRepository;
        this.packConversionService = packConversionService;
        this.saleMapper = saleMapper;
        this.dealMapper = dealMapper;
        this.authenticatedUserProvider = authenticatedUserProvider;
        this.companyService = companyService;
        this.companyContextProvider = companyContextProvider;
        this.readThroughCache = readThroughCache;
        this.modulePermissionChecker = modulePermissionChecker;
    }

    /**
     * Creates a new sale.
     *
     * <p>The sale belongs to the company of the session; only a session without
     * a company falls back to the identifier supplied in the request. Every
     * product line is resolved inside that same company, so a sale can never
     * decrement the stock of a product owned by another company nor mix a
     * product of one company with a sale recorded under another. When neither
     * source provides a company the sale is rejected, keeping the sales page
     * and this write scoped identically.</p>
     *
     * <p>When a line is registered in a pack unit, the stored quantity is the
     * quantity multiplied by the pack size, matching the base units removed
     * from stock.</p>
     *
     * <p>When the request carries a branch identifier, the same base quantity
     * is also subtracted from that branch of every sold product. Products
     * without branches, or without the requested branch, reject the sale.</p>
     *
     * <p>A session whose token carries a {@code branchOid} claim may only sell
     * through that branch: a missing or different request branch is rejected.
     * Sessions without the claim, including root, choose the branch freely.</p>
     *
     * <p>When the request carries payment method lines, their amounts must add
     * up to the sale total and are stored with the sale.</p>
     *
     * <p>The sale number is reserved atomically per company by the repository,
     * so concurrent sales of the same company cannot reuse it.</p>
     *
     * @param request Create sale request.
     * @return Created sale response.
     * @throws ResourceNotFoundException when no company can be resolved, a product is missing from it or the user does not exist.
     */
    public SaleResponse createSale(CreateSaleRequest request) {
        modulePermissionChecker.requirePermission(ModuleConstants.SALES_LINK, ModulePermissionAction.CREATE);
        saleValidator.validateCreateRequest(request);

        String userOid = authenticatedUserProvider.getCurrentUserOid();
        User user = userRepository.findById(userOid)
                .orElseThrow(() -> new ResourceNotFoundException(SaleConstants.USER_NOT_FOUND));

        CompanyOid companyOid = companyService.resolveRequiredCompanyOid(request.getCompanyOid());
        String branchOid = resolveSaleBranchOid(request.getBranchOid());
        PreparedSale preparedSale = prepareProducts(companyOid, request.getProducts(), branchOid);

        long saleNumber = saleRepository.nextSaleNumber(companyOid);
        List<SalePaymentMethod> paymentMethods = toPaymentMethods(request.getPaymentMethods());
        Sale sale = Sale.place(
                saleNumber,
                preparedSale.products(),
                user.getId(),
                request.getNotes(),
                companyOid,
                paymentMethods,
                branchOid
        );

        preparedSale.updatedProducts().forEach(productRepository::save);
        Sale savedSale = saleRepository.save(sale);
        evictSaleViews(companyOid);
        return saleMapper.toResponse(savedSale);
    }

    /**
     * Converts the optional payment method lines of a request to domain entities.
     *
     * @param requestedPaymentMethods Payment method lines supplied in the request, may be null or empty.
     * @return Payment method lines to store with the sale, or null when none were supplied.
     */
    private List<SalePaymentMethod> toPaymentMethods(
            List<CreateSalePaymentMethodRequest> requestedPaymentMethods
    ) {
        if (requestedPaymentMethods == null || requestedPaymentMethods.isEmpty()) {
            return null;
        }
        return requestedPaymentMethods.stream()
                .map(paymentMethod -> SalePaymentMethod.builder()
                        .oid(paymentMethod.getOid())
                        .name(paymentMethod.getName())
                        .amount(paymentMethod.getAmount())
                        .build())
                .toList();
    }

    /**
     * Resolves the branch the sale is recorded for.
     *
     * <p>A session whose token carries a {@code branchOid} claim is bound to
     * that branch: the request must repeat the same identifier or the sale is
     * rejected. Sessions without the claim, including root and branchless
     * users, may choose the branch through the request.</p>
     *
     * @param requestedBranchOid Branch identifier supplied in the request.
     * @return Branch identifier to apply to the sale.
     * @throws AccessDeniedException when the session branch differs from the requested one.
     */
    private String resolveSaleBranchOid(String requestedBranchOid) {
        String normalizedBranchOid = requestedBranchOid == null || requestedBranchOid.isBlank()
                ? null
                : requestedBranchOid.trim();
        return companyContextProvider.currentBranchOid()
                .map(sessionBranchOid -> requireMatchingBranch(sessionBranchOid, normalizedBranchOid))
                .orElse(normalizedBranchOid);
    }

    /**
     * Verifies that the requested branch matches the session branch.
     *
     * @param sessionBranchOid Branch identifier carried by the token.
     * @param requestedBranchOid Branch identifier supplied in the request.
     * @return The session branch identifier.
     * @throws AccessDeniedException when the request omits the branch or carries a different one.
     */
    private String requireMatchingBranch(String sessionBranchOid, String requestedBranchOid) {
        String requested = requestedBranchOid == null ? null : requestedBranchOid.trim();
        if (requested == null || requested.isEmpty() || !sessionBranchOid.equals(requested)) {
            throw new AccessDeniedException(SaleConstants.BRANCH_MISMATCH);
        }
        return sessionBranchOid;
    }

    /**
     * Retrieves today's sales.
     *
     * <p>The owning company comes from the session first; when the session has
     * none, the supplied company identifier is used and validated.</p>
     *
     * @param requestedCompanyOid Company identifier from the request, used when the session has none.
     * @return List of sale responses.
     */
    public List<SaleResponse> getTodaySales(String requestedCompanyOid) {
        return getTodaySales(requestedCompanyOid, null, false, false);
    }

    /**
     * Retrieves today's sales filtered by the resolved branch.
     *
     * @param requestedCompanyOid Company identifier from the request, used when the session has none.
     * @param requestedBranchOid Branch identifier from the request, falls back to the session branch.
     * @return List of sale responses.
     */
    public List<SaleResponse> getTodaySales(String requestedCompanyOid, String requestedBranchOid) {
        return getTodaySales(requestedCompanyOid, requestedBranchOid, false, false);
    }

    /**
     * Retrieves today's sales for the resolved branch scope.
     *
     * @param requestedCompanyOid Company identifier from the request, used when the session has none.
     * @param requestedBranchOid Branch identifier from the request, falls back to the session branch.
     * @param allBranches True to include all company sales regardless of branch.
     * @param withoutBranch True to include only sales without an assigned branch.
     * @return List of sale responses.
     */
    public List<SaleResponse> getTodaySales(
            String requestedCompanyOid,
            String requestedBranchOid,
            boolean allBranches,
            boolean withoutBranch
    ) {
        modulePermissionChecker.requirePermission(ModuleConstants.SALES_LINK, ModulePermissionAction.VIEW);
        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        SaleBranchFilter branchFilter = resolveReadBranchFilter(requestedBranchOid, allBranches, withoutBranch);
        LocalDate today = LocalDate.now();
        List<Sale> sales = saleRepository.findBySaleDate(companyOid, today, branchFilter);
        return toResponses(companyOid, sales);
    }

    /**
     * Retrieves sales by date range.
     *
     * <p>The owning company comes from the session first; when the session has
     * none, the supplied company identifier is used and validated.</p>
     *
     * @param requestedCompanyOid Company identifier from the request, used when the session has none.
     * @param startDate Start date.
     * @param endDate End date.
     * @return List of sale responses.
     */
    public List<SaleResponse> getSalesByDateRange(String requestedCompanyOid, LocalDate startDate, LocalDate endDate) {
        return getSalesByDateRange(requestedCompanyOid, startDate, endDate, null, false, false);
    }

    /**
     * Retrieves sales by date range filtered by the resolved branch.
     *
     * @param requestedCompanyOid Company identifier from the request, used when the session has none.
     * @param startDate Start date.
     * @param endDate End date.
     * @param requestedBranchOid Branch identifier from the request, falls back to the session branch.
     * @return List of sale responses.
     */
    public List<SaleResponse> getSalesByDateRange(
            String requestedCompanyOid,
            LocalDate startDate,
            LocalDate endDate,
            String requestedBranchOid
    ) {
        return getSalesByDateRange(requestedCompanyOid, startDate, endDate, requestedBranchOid, false, false);
    }

    /**
     * Retrieves sales by date range for the resolved branch scope.
     *
     * @param requestedCompanyOid Company identifier from the request, used when the session has none.
     * @param startDate Start date.
     * @param endDate End date.
     * @param requestedBranchOid Branch identifier from the request, falls back to the session branch.
     * @param allBranches True to include all company sales regardless of branch.
     * @param withoutBranch True to include only sales without an assigned branch.
     * @return List of sale responses.
     */
    public List<SaleResponse> getSalesByDateRange(
            String requestedCompanyOid,
            LocalDate startDate,
            LocalDate endDate,
            String requestedBranchOid,
            boolean allBranches,
            boolean withoutBranch
    ) {
        modulePermissionChecker.requirePermission(ModuleConstants.SALES_LINK, ModulePermissionAction.VIEW);
        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        SaleBranchFilter branchFilter = resolveReadBranchFilter(requestedBranchOid, allBranches, withoutBranch);
        LocalDateTime startDateTime = DateUtils.startOfDay(startDate);
        LocalDateTime endDateTime = DateUtils.endOfDay(endDate);

        List<Sale> sales = saleRepository.findBySaleDateBetween(companyOid, startDateTime, endDateTime, branchFilter);
        return toResponses(companyOid, sales);
    }

    /**
     * Resolves the branch scope applied to a sale read.
     *
     * <p>Precedence: {@code allBranches} (all company sales, including sales with
     * branch and legacy branchless ones), then {@code withoutBranch} (only sales
     * with no branch assigned). Otherwise the request {@code branchOid} wins,
     * then the session token branch, and when neither exists all company sales.</p>
     *
     * @param requestedBranchOid Branch identifier supplied by the caller, may be null or blank.
     * @param allBranches Flag to bypass any branch filter.
     * @param withoutBranch Flag to read only branchless sales.
     * @return Branch filter to apply to repository reads and cache keys.
     */
    private SaleBranchFilter resolveReadBranchFilter(
            String requestedBranchOid,
            boolean allBranches,
            boolean withoutBranch
    ) {
        if (allBranches) {
            return SaleBranchFilter.all();
        }
        if (withoutBranch) {
            return SaleBranchFilter.withoutBranch();
        }
        return SaleBranchFilter.byBranch(effectiveReadBranchOid(requestedBranchOid));
    }

    /**
     * Resolves the branch identifier from the request or the session token.
     *
     * @param requestedBranchOid Branch identifier supplied by the caller.
     * @return Trimmed branch identifier, or null when neither source has one.
     */
    private String effectiveReadBranchOid(String requestedBranchOid) {
        if (requestedBranchOid != null && !requestedBranchOid.isBlank()) {
            return requestedBranchOid.trim();
        }
        return companyContextProvider.currentBranchOid()
                .map(String::trim)
                .filter(branch -> !branch.isEmpty())
                .orElse(null);
    }

    /**
     * Retrieves one cursor page of sales by date range with an optional product name filter.
     *
     * <p>The same date range, company and branch resolution of
     * {@link #getSalesByDateRange(String, LocalDate, LocalDate, String)} are
     * applied, but only the requested page is returned. The product filter
     * matches any line whose product name contains the term, ignoring case.
     * Navigation is keyset based: {@code cursor} is the opaque boundary sent
     * back by a previous response and {@code direction} selects whether the
     * page moves forward or backward, so no page offset is ever skipped over.
     * Invalid parameters are rejected instead of silently falling back to
     * defaults. Identical reads are served from the cache until a sale is
     * registered or the hourly expiry is reached.</p>
     *
     * @param requestedCompanyOid Company identifier from the request, used when the session has none.
     * @param startDate Start date.
     * @param endDate End date.
     * @param productName Optional product name fragment to filter by.
     * @param sortBy Sort field: {@code date} or {@code total}.
     * @param sortDirection Sort direction: {@code asc} or {@code desc}.
     * @param cursor Opaque boundary cursor, null for the first page.
     * @param direction Navigation direction: {@code next} or {@code previous}.
     * @param size Page size.
     * @return Cursor page of sale responses.
     */
    public CursorPageResponse<SaleResponse> getSalesHistoryPage(
            String requestedCompanyOid,
            LocalDate startDate,
            LocalDate endDate,
            String productName,
            String sortBy,
            String sortDirection,
            String cursor,
            String direction,
            int size
    ) {
        return getSalesHistoryPage(
                requestedCompanyOid, startDate, endDate, null, productName,
                sortBy, sortDirection, cursor, direction, size, false, false);
    }

    /**
     * Retrieves one cursor page of sales scoped by the resolved branch.
     *
     * @param requestedCompanyOid Company identifier from the request, used when the session has none.
     * @param startDate Start date.
     * @param endDate End date.
     * @param requestedBranchOid Branch identifier from the request, falls back to the session branch.
     * @param productName Optional product name fragment to filter by.
     * @param sortBy Sort field: {@code date} or {@code total}.
     * @param sortDirection Sort direction: {@code asc} or {@code desc}.
     * @param cursor Opaque boundary cursor, null for the first page.
     * @param direction Navigation direction: {@code next} or {@code previous}.
     * @param size Page size.
     * @return Cursor page of sale responses.
     */
    public CursorPageResponse<SaleResponse> getSalesHistoryPage(
            String requestedCompanyOid,
            LocalDate startDate,
            LocalDate endDate,
            String requestedBranchOid,
            String productName,
            String sortBy,
            String sortDirection,
            String cursor,
            String direction,
            int size
    ) {
        return getSalesHistoryPage(
                requestedCompanyOid, startDate, endDate, requestedBranchOid, productName,
                sortBy, sortDirection, cursor, direction, size, false, false);
    }

    /**
     * Retrieves one cursor page of sales for the resolved branch scope.
     *
     * @param requestedCompanyOid Company identifier from the request, used when the session has none.
     * @param startDate Start date.
     * @param endDate End date.
     * @param requestedBranchOid Branch identifier from the request, falls back to the session branch.
     * @param productName Optional product name fragment to filter by.
     * @param sortBy Sort field: {@code date} or {@code total}.
     * @param sortDirection Sort direction: {@code asc} or {@code desc}.
     * @param cursor Opaque boundary cursor, null for the first page.
     * @param direction Navigation direction: {@code next} or {@code previous}.
     * @param size Page size.
     * @param allBranches True to include all company sales regardless of branch.
     * @param withoutBranch True to include only sales without an assigned branch.
     * @return Cursor page of sale responses.
     */
    public CursorPageResponse<SaleResponse> getSalesHistoryPage(
            String requestedCompanyOid,
            LocalDate startDate,
            LocalDate endDate,
            String requestedBranchOid,
            String productName,
            String sortBy,
            String sortDirection,
            String cursor,
            String direction,
            int size,
            boolean allBranches,
            boolean withoutBranch
    ) {
        modulePermissionChecker.requirePermission(ModuleConstants.SALES_LINK, ModulePermissionAction.VIEW);
        String normalizedDirection = CursorCodec.normalizeDirection(direction);
        validateHistoryPageParams(size, sortBy, sortDirection, normalizedDirection);
        String normalizedSortBy = normalizeHistorySortBy(sortBy);
        boolean ascending = SaleConstants.SALES_HISTORY_SORT_DIRECTION_ASC.equalsIgnoreCase(sortDirection);
        boolean forward = CursorConstants.DIRECTION_NEXT.equals(normalizedDirection);
        CursorCodec.Parts cursorParts = CursorCodec.decodeRequired(cursor);
        boolean totalSort = SaleConstants.SALES_HISTORY_SORT_TOTAL.equals(normalizedSortBy);
        Double cursorTotal = cursorParts != null && totalSort
                ? CursorCodec.parseDouble(cursorParts.value())
                : null;
        LocalDateTime cursorDate = cursorParts != null && !totalSort
                ? CursorCodec.parseDate(cursorParts.value())
                : null;
        String cursorId = cursorParts != null ? cursorParts.id() : null;

        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        SaleBranchFilter branchFilter = resolveReadBranchFilter(requestedBranchOid, allBranches, withoutBranch);
        LocalDateTime startDateTime = DateUtils.startOfDay(startDate);
        LocalDateTime endDateTime = DateUtils.endOfDay(endDate);
        String normalizedFilter = normalizeHistoryFilter(productName);
        String cursorSignature = cursor != null ? cursor : "";
        CompanyCacheKey key = CompanyCacheKey.of(
                companyOid.value(),
                startDateTime,
                endDateTime,
                branchFilter,
                normalizedFilter,
                normalizedSortBy,
                ascending,
                normalizedDirection,
                cursorSignature,
                size
        );

        return readThroughCache.get(SaleConstants.CACHE_SALES_HISTORY_PAGE, key, () -> {
            List<Sale> fetched = saleRepository.findCursorPageBySaleDateBetween(
                    companyOid,
                    startDateTime,
                    endDateTime,
                    branchFilter,
                    normalizedFilter,
                    normalizedSortBy,
                    ascending,
                    cursorTotal,
                    cursorDate,
                    cursorId,
                    size + 1,
                    forward
            );
            CursorPageAssembler.Assembly<Sale> assembly = CursorPageAssembler.assemble(
                    fetched,
                    size,
                    forward,
                    cursorId != null,
                    sale -> cursorOf(sale, totalSort)
            );

            return new CursorPageResponse<>(
                    toResponses(companyOid, assembly.content()),
                    size,
                    assembly.hasNext(),
                    assembly.hasPrevious(),
                    assembly.nextCursor(),
                    assembly.previousCursor()
            );
        });
    }

    /**
     * Builds the opaque cursor of a sale for the configured sort field.
     *
     * @param sale Boundary sale.
     * @param totalSort Whether the list is sorted by total instead of date.
     * @return Cursor carrying the sort value and the identifier.
     */
    private String cursorOf(Sale sale, boolean totalSort) {
        String value = totalSort
                ? String.valueOf(valueOrZero(sale.getTotalSalePrice()))
                : (sale.getSaleDate() != null ? sale.getSaleDate() : LocalDateTime.now()).toString();
        return CursorCodec.encode(value, sale.getId());
    }


    /**
     * Validates the pagination and sorting parameters of the sales history page.
     *
     * @param size Page size.
     * @param sortBy Sort field.
     * @param sortDirection Sort direction.
     * @param direction Navigation direction.
     */
    private void validateHistoryPageParams(int size, String sortBy, String sortDirection, String direction) {
        List<String> errors = new ArrayList<>();
        if (size < 1 || size > SaleConstants.SALES_HISTORY_PAGE_MAX_SIZE) {
            errors.add(SaleConstants.SALES_HISTORY_SIZE_INVALID);
        }
        if (sortBy != null && !isAllowedHistorySortBy(sortBy)) {
            errors.add(SaleConstants.SALES_HISTORY_SORT_INVALID);
        }
        if (sortDirection != null
                && !SaleConstants.SALES_HISTORY_SORT_DIRECTION_ASC.equalsIgnoreCase(sortDirection)
                && !SaleConstants.SALES_HISTORY_SORT_DIRECTION_DESC.equalsIgnoreCase(sortDirection)) {
            errors.add(SaleConstants.SALES_HISTORY_SORT_INVALID);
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
     * Checks whether a sort field is part of the sales history whitelist.
     *
     * @param sortBy Sort field supplied by the caller.
     * @return True when the field is allowed.
     */
    private boolean isAllowedHistorySortBy(String sortBy) {
        return SaleConstants.SALES_HISTORY_SORT_DATE.equalsIgnoreCase(sortBy)
                || SaleConstants.SALES_HISTORY_SORT_TOTAL.equalsIgnoreCase(sortBy);
    }

    /**
     * Normalizes the sales history sort field to its canonical lowercase value.
     *
     * @param sortBy Sort field supplied by the caller, may be null.
     * @return Canonical sort field, {@code date} when absent.
     */
    private String normalizeHistorySortBy(String sortBy) {
        if (sortBy == null) {
            return SaleConstants.SALES_HISTORY_SORT_DATE;
        }
        return sortBy.toLowerCase();
    }

    /**
     * Normalizes the optional product filter so equivalent filters share the
     * same cache entry; the repository matches the term ignoring case.
     *
     * @param productName Product name fragment, may be null.
     * @return Trimmed lowercase fragment, empty when absent.
     */
    private String normalizeHistoryFilter(String productName) {
        return productName == null ? "" : productName.trim().toLowerCase();
    }

    /**
     * Computes the aggregated metrics of the sales history summary.
     *
     * <p>The same company and date range used by the history are applied to the
     * sales and the expenses, so the summary always matches the listed sales.
     * Gross profit is the revenue minus the real cost of the products sold and
     * net profit is the gross profit minus the expenses of the range. Identical
     * ranges are served from the cache until a sale or an expense is registered
     * or the hourly expiry is reached.</p>
     *
     * @param requestedCompanyOid Company identifier from the request, used when the session has none.
     * @param startDate Start date.
     * @param endDate End date.
     * @return Summary with the totals, gross profit and net profit.
     */
    public SaleHistorySummaryResponse getHistorySummary(
            String requestedCompanyOid,
            LocalDate startDate,
            LocalDate endDate
    ) {
        return getHistorySummary(requestedCompanyOid, startDate, endDate, null, false, false);
    }

    /**
     * Computes the summary of the sales of the resolved branch within a range.
     *
     * @param requestedCompanyOid Company identifier from the request, used when the session has none.
     * @param startDate Start date.
     * @param endDate End date.
     * @param requestedBranchOid Branch identifier from the request, falls back to the session branch.
     * @return Summary with the totals, gross profit and net profit.
     */
    public SaleHistorySummaryResponse getHistorySummary(
            String requestedCompanyOid,
            LocalDate startDate,
            LocalDate endDate,
            String requestedBranchOid
    ) {
        return getHistorySummary(requestedCompanyOid, startDate, endDate, requestedBranchOid, false, false);
    }

    /**
     * Computes the summary of the sales for the resolved branch scope within a range.
     *
     * <p>Sales are filtered by the resolved branch scope (all branches, specific
     * branch or without branch). Expenses carry no branch attribute, so expenses
     * of the company range are kept unchanged.</p>
     *
     * @param requestedCompanyOid Company identifier from the request, used when the session has none.
     * @param startDate Start date.
     * @param endDate End date.
     * @param requestedBranchOid Branch identifier from the request, falls back to the session branch.
     * @param allBranches True to include all company sales regardless of branch.
     * @param withoutBranch True to include only sales without an assigned branch.
     * @return Summary with the totals, gross profit and net profit.
     */
    public SaleHistorySummaryResponse getHistorySummary(
            String requestedCompanyOid,
            LocalDate startDate,
            LocalDate endDate,
            String requestedBranchOid,
            boolean allBranches,
            boolean withoutBranch
    ) {
        modulePermissionChecker.requirePermission(ModuleConstants.SALES_LINK, ModulePermissionAction.VIEW);
        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        SaleBranchFilter branchFilter = resolveReadBranchFilter(requestedBranchOid, allBranches, withoutBranch);
        LocalDateTime startDateTime = DateUtils.startOfDay(startDate);
        LocalDateTime endDateTime = DateUtils.endOfDay(endDate);
        CompanyCacheKey key = CompanyCacheKey.of(
                companyOid.value(),
                startDateTime,
                endDateTime,
                branchFilter
        );

        return readThroughCache.get(
                SaleConstants.CACHE_SALES_HISTORY_SUMMARY,
                key,
                () -> summarizeSales(companyOid, startDateTime, endDateTime, branchFilter)
        );
    }

    /**
     * Computes the totals, gross profit and net profit of the given range.
     *
     * @param companyOid Owning company.
     * @param startDateTime Effective start of the range.
     * @param endDateTime Effective end of the range.
     * @param branchFilter Branch scope to filter sales.
     * @return Summary of the range.
     */
    private SaleHistorySummaryResponse summarizeSales(
            CompanyOid companyOid,
            LocalDateTime startDateTime,
            LocalDateTime endDateTime,
            SaleBranchFilter branchFilter
    ) {
        List<Sale> sales = saleRepository.findBySaleDateBetween(companyOid, startDateTime, endDateTime, branchFilter);
        List<Expense> expenses = expenseRepository.findActiveAndNotDeletedByCompanyAndDateRange(
                companyOid,
                startDateTime,
                endDateTime
        );

        Money totalRevenue = sumSales(sales, Sale::getTotalSalePrice);
        Money totalCost = sumSales(sales, Sale::getTotalCost);
        Money totalExpenses = expenses.stream()
                .map(expense -> Money.of(valueOrZero(expense.getAmount())))
                .reduce(Money.zero(), Money::add);

        Money grossProfit = Money.of(totalRevenue.toDouble() - totalCost.toDouble());
        Money netProfit = Money.of(grossProfit.toDouble() - totalExpenses.toDouble());

        return new SaleHistorySummaryResponse(
                (long) sales.size(),
                totalRevenue.toDouble(),
                totalCost.toDouble(),
                grossProfit.toDouble(),
                totalExpenses.toDouble(),
                netProfit.toDouble()
        );
    }

    /**
     * Invalidates the cached views affected by a registered sale.
     *
     * <p>The sale changes the history and its summary, and also the stock shown
     * by the products list.</p>
     *
     * @param companyOid Owning company of the sale.
     */
    private void evictSaleViews(CompanyOid companyOid) {
        String companyKey = companyOid.value();
        readThroughCache.evictCompany(SaleConstants.CACHE_SALES_HISTORY_PAGE, companyKey);
        readThroughCache.evictCompany(SaleConstants.CACHE_SALES_HISTORY_SUMMARY, companyKey);
        readThroughCache.evictCompany(ProductConstants.CACHE_PRODUCTS_PAGE, companyKey);
    }

    /**
     * Sums a monetary field across the given sales.
     *
     * @param sales Sales to sum.
     * @param field Field to read from each sale.
     * @return Summed amount.
     */
    private Money sumSales(List<Sale> sales, Function<Sale, Double> field) {
        return sales.stream()
                .map(sale -> Money.of(valueOrZero(field.apply(sale))))
                .reduce(Money.zero(), Money::add);
    }

    private double valueOrZero(Double value) {
        return Objects.requireNonNullElse(value, 0.0);
    }

    private List<SaleResponse> toResponses(CompanyOid companyOid, List<Sale> sales) {
        return saleMapper.toResponseListWithDetails(
                sales,
                loadUnitsOfMeasure(companyOid, sales),
                loadProducts(companyOid, sales),
                loadPromotions(companyOid, sales)
        );
    }

    /**
     * Loads the active promotions of the products referenced by the given
     * sales, grouped by product identifier.
     *
     * <p>All active, non-deleted deals of the company are fetched once and
     * filtered to the referenced products, so the join behaves like an inner
     * join: a product line whose product has no active promotion gets an
     * empty promotion list.</p>
     *
     * @param companyOid Owning company identifier.
     * @param sales Sales whose product promotions must be resolved.
     * @return Active promotions keyed by product identifier.
     */
    private Map<String, List<DealResponse>> loadPromotions(CompanyOid companyOid, List<Sale> sales) {
        Set<String> referencedOids = sales.stream()
                .flatMap(sale -> sale.getProducts().stream())
                .map(SaleProduct::getProductOid)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (referencedOids.isEmpty()) {
            return Map.of();
        }
        return dealRepository.findActiveNotDeletedByCompany(companyOid).stream()
                .filter(deal -> referencedOids.contains(deal.getProductOid()))
                .collect(Collectors.groupingBy(
                        Deal::getProductOid,
                        Collectors.mapping(dealMapper::toResponse, Collectors.toList())
                ));
    }

    /**
     * Resolves, converts and decreases the stock of every requested product.
     *
     * <p>Repeated product identifiers accumulate their quantities in the same
     * product instance before it is persisted, so a single sale cannot read a
     * stale stock value for the same product.</p>
     *
     * @param companyOid Owning company identifier.
     * @param requestedProducts Product lines supplied in the request.
     * @param branchOid Branch to subtract the sold quantity from, ignored when null or blank.
     * @return Sale product lines ready to be attached to the sale and the products with decreased stock.
     */
    private PreparedSale prepareProducts(
            CompanyOid companyOid,
            List<CreateSaleProductRequest> requestedProducts,
            String branchOid
    ) {
        Map<String, Product> productsByOid = new LinkedHashMap<>();
        Map<String, UnitOfMeasure> unitsByOid = new LinkedHashMap<>();
        List<SaleProduct> products = new ArrayList<>();

        for (CreateSaleProductRequest request : requestedProducts) {
            Product product = productsByOid.computeIfAbsent(
                    request.getProductOid(),
                    oid -> requireProduct(companyOid, oid)
            );
            UnitOfMeasure unitOfMeasure = unitsByOid.computeIfAbsent(
                    request.getUnitOfMeasureOid(),
                    oid -> unitOfMeasureValidator.requireActive(companyOid, oid)
            );
            int baseQuantity = packConversionService.toBaseUnits(
                    request.getQuantity(),
                    unitOfMeasure.isPack(),
                    product.getPackSize(),
                    SaleConstants.SALE_PACK_SIZE_REQUIRED
            );
            Product updatedProduct = product.decreaseStock(baseQuantity, branchOid);
            productsByOid.put(request.getProductOid(), updatedProduct);

            products.add(buildSaleProduct(product, baseQuantity, request));
        }

        return new PreparedSale(products, List.copyOf(productsByOid.values()));
    }

    private Product requireProduct(CompanyOid companyOid, String productOid) {
        return productRepository.findByIdAndCompany(companyOid, productOid)
                .orElseThrow(() -> new ResourceNotFoundException(SaleConstants.PRODUCT_NOT_FOUND));
    }

    private SaleProduct buildSaleProduct(Product product, int baseQuantity, CreateSaleProductRequest request) {
        Money unitRealCost = Money.of(product.getUnitRealCost() != null
                ? product.getUnitRealCost()
                : product.getRealCost());
        Money unitPublicCost = Money.of(product.getUnitPublicCost() != null
                ? product.getUnitPublicCost()
                : product.getRealCost());
        return SaleProduct.builder()
                .productOid(request.getProductOid())
                .productName(product.getName())
                .quantity(baseQuantity)
                .unitOfMeasureOid(request.getUnitOfMeasureOid())
                .partialPrice(request.getPartialPrice())
                .unitRealCost(unitRealCost)
                .unitPublicCost(unitPublicCost)
                .build();
    }

    /**
     * Loads the active units of measure referenced by the given sales.
     *
     * <p>Only the units of the resolved company are considered, so the join
     * behaves like an inner join: a line whose unit is missing, inactive or
     * owned by another company keeps a {@code null} name and abbreviation.</p>
     *
     * @param companyOid Owning company identifier.
     * @param sales Sales whose unit identifiers must be resolved.
     * @return Referenced units of measure keyed by identifier.
     */
    private Map<String, UnitOfMeasure> loadUnitsOfMeasure(CompanyOid companyOid, List<Sale> sales) {
        Set<String> referencedOids = sales.stream()
                .flatMap(sale -> sale.getProducts().stream())
                .map(SaleProduct::getUnitOfMeasureOid)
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
     * Loads the products associated with the given sales.
     *
     * @param companyOid Owning company identifier.
     * @param sales Sales whose products must be resolved.
     * @return Referenced products keyed by identifier.
     */
    private Map<String, Product> loadProducts(CompanyOid companyOid, List<Sale> sales) {
        Set<String> referencedOids = sales.stream()
                .flatMap(sale -> sale.getProducts().stream())
                .map(SaleProduct::getProductOid)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (referencedOids.isEmpty()) {
            return Map.of();
        }
        return productRepository.findByIds(companyOid, referencedOids).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity(), (first, second) -> first));
    }

    private record PreparedSale(List<SaleProduct> products, List<Product> updatedProducts) {
    }
}
