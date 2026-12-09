package com.contatodo.application.services;

import com.contatodo.application.dto.request.CreateSaleProductRequest;
import com.contatodo.application.dto.request.CreateSaleRequest;
import com.contatodo.application.dto.response.SaleHistorySummaryResponse;
import com.contatodo.application.dto.response.SaleResponse;
import com.contatodo.application.mapper.SaleMapper;
import com.contatodo.application.port.AuthenticatedUserProvider;
import com.contatodo.application.validators.SaleValidator;
import com.contatodo.application.validators.UnitOfMeasureValidator;
import com.contatodo.domain.entities.Expense;
import com.contatodo.domain.entities.Product;
import com.contatodo.domain.entities.Sale;
import com.contatodo.domain.entities.SaleProduct;
import com.contatodo.domain.entities.UnitOfMeasure;
import com.contatodo.domain.entities.User;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.model.Money;
import com.contatodo.domain.repositories.ExpenseRepository;
import com.contatodo.domain.repositories.ProductRepository;
import com.contatodo.domain.repositories.SaleRepository;
import com.contatodo.domain.repositories.UnitOfMeasureRepository;
import com.contatodo.domain.repositories.UserRepository;
import com.contatodo.shared.constants.SaleConstants;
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
import java.util.Optional;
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
    private final UserRepository userRepository;
    private final SaleValidator saleValidator;
    private final UnitOfMeasureValidator unitOfMeasureValidator;
    private final UnitOfMeasureRepository unitOfMeasureRepository;
    private final PackConversionService packConversionService;
    private final SaleMapper saleMapper;
    private final AuthenticatedUserProvider authenticatedUserProvider;
    private final CompanyService companyService;

    /**
     * Creates a sale service.
     *
     * @param saleRepository Sale repository port.
     * @param expenseRepository Expense repository port used by the history summary.
     * @param productRepository Product repository port.
     * @param userRepository User repository port.
     * @param saleValidator Sale validator.
     * @param unitOfMeasureValidator Unit of measure validator.
     * @param unitOfMeasureRepository Unit of measure repository used to join names on reads.
     * @param packConversionService Shared pack to base unit converter.
     * @param saleMapper Sale mapper.
     * @param authenticatedUserProvider Authenticated user provider.
     * @param companyService Company service used to resolve the owning company.
     */
    public SaleService(
            SaleRepository saleRepository,
            ExpenseRepository expenseRepository,
            ProductRepository productRepository,
            UserRepository userRepository,
            SaleValidator saleValidator,
            UnitOfMeasureValidator unitOfMeasureValidator,
            UnitOfMeasureRepository unitOfMeasureRepository,
            PackConversionService packConversionService,
            SaleMapper saleMapper,
            AuthenticatedUserProvider authenticatedUserProvider,
            CompanyService companyService
    ) {
        this.saleRepository = saleRepository;
        this.expenseRepository = expenseRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.saleValidator = saleValidator;
        this.unitOfMeasureValidator = unitOfMeasureValidator;
        this.unitOfMeasureRepository = unitOfMeasureRepository;
        this.packConversionService = packConversionService;
        this.saleMapper = saleMapper;
        this.authenticatedUserProvider = authenticatedUserProvider;
        this.companyService = companyService;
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
     * @param request Create sale request.
     * @return Created sale response.
     * @throws ResourceNotFoundException when no company can be resolved, a product is missing from it or the user does not exist.
     */
    public SaleResponse createSale(CreateSaleRequest request) {
        saleValidator.validateCreateRequest(request);

        String userOid = authenticatedUserProvider.getCurrentUserOid();
        User user = userRepository.findById(userOid)
                .orElseThrow(() -> new ResourceNotFoundException(SaleConstants.USER_NOT_FOUND));

        CompanyOid companyOid = companyService.resolveRequiredCompanyOid(request.getCompanyOid());
        PreparedSale preparedSale = prepareProducts(companyOid, request.getProducts(), request.getBranchOid());

        Long saleNumber = generateDailySaleNumber(companyOid);
        Sale sale = Sale.place(
                saleNumber,
                preparedSale.products(),
                user.getId(),
                request.getNotes(),
                companyOid
        );

        preparedSale.updatedProducts().forEach(productRepository::save);
        Sale savedSale = saleRepository.save(sale);
        return saleMapper.toResponse(savedSale);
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
        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        LocalDate today = LocalDate.now();
        List<Sale> sales = saleRepository.findBySaleDate(companyOid, today);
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
        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        LocalDateTime startDateTime = DateUtils.startOfDay(startDate);
        LocalDateTime endDateTime = DateUtils.endOfDay(endDate);

        List<Sale> sales = saleRepository.findBySaleDateBetween(companyOid, startDateTime, endDateTime);
        return toResponses(companyOid, sales);
    }

    /**
     * Computes the aggregated metrics of the sales history summary.
     *
     * <p>The same company and date range used by the history are applied to the
     * sales and the expenses, so the summary always matches the listed sales.
     * Gross profit is the revenue minus the real cost of the products sold and
     * net profit is the gross profit minus the expenses of the range.</p>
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
        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        LocalDateTime startDateTime = DateUtils.startOfDay(startDate);
        LocalDateTime endDateTime = DateUtils.endOfDay(endDate);

        List<Sale> sales = saleRepository.findBySaleDateBetween(companyOid, startDateTime, endDateTime);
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
                loadProducts(companyOid, sales)
        );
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

    /**
     * Generates the next daily sale number for the current company.
     *
     * @return Next available sale number for today.
     */
    private Long generateDailySaleNumber(CompanyOid companyOid) {
        LocalDate today = LocalDate.now();
        LocalDateTime startOfDay = DateUtils.startOfDay(today);
        LocalDateTime endOfDay = DateUtils.endOfDay(today);

        Optional<Long> highestSaleNumber = saleRepository.findBySaleDateBetween(companyOid, startOfDay, endOfDay)
                .stream()
                .map(Sale::getSaleNumber)
                .max(Long::compareTo);
        return highestSaleNumber.map(number -> number + 1).orElse(1L);
    }

    private record PreparedSale(List<SaleProduct> products, List<Product> updatedProducts) {
    }
}
