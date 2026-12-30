package com.contatodo.application.services;

import com.contatodo.application.cache.ReadThroughCache;
import com.contatodo.application.cursor.CursorCodec;
import com.contatodo.application.dto.request.CreateSalePaymentMethodRequest;
import com.contatodo.application.dto.request.CreateSaleProductRequest;
import com.contatodo.application.dto.request.CreateSaleRequest;
import com.contatodo.application.dto.response.CursorPageResponse;
import com.contatodo.application.dto.response.SaleHistorySummaryResponse;
import com.contatodo.application.dto.response.SaleResponse;
import com.contatodo.application.mapper.DealMapper;
import com.contatodo.application.mapper.SaleMapper;
import com.contatodo.application.port.AuthenticatedUserProvider;
import com.contatodo.application.port.CompanyContextProvider;
import com.contatodo.application.port.ModulePermissionChecker;
import com.contatodo.application.validators.SaleValidator;
import com.contatodo.application.validators.UnitOfMeasureValidator;
import com.contatodo.domain.entities.Expense;
import com.contatodo.domain.entities.Product;
import com.contatodo.domain.entities.Sale;
import com.contatodo.application.dto.response.DealResponse;
import com.contatodo.domain.entities.Deal;
import com.contatodo.domain.entities.SaleProduct;
import com.contatodo.domain.entities.UnitOfMeasure;
import com.contatodo.domain.entities.User;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.model.ProductBranch;
import com.contatodo.domain.model.SaleBranchFilter;
import com.contatodo.domain.repositories.DealRepository;
import com.contatodo.domain.repositories.ExpenseRepository;
import com.contatodo.domain.repositories.ProductRepository;
import com.contatodo.domain.repositories.SaleRepository;
import com.contatodo.domain.repositories.UnitOfMeasureRepository;
import com.contatodo.domain.repositories.UserRepository;
import com.contatodo.shared.constants.AuthConstants;
import com.contatodo.shared.constants.CursorConstants;
import com.contatodo.shared.constants.SaleConstants;
import com.contatodo.shared.exceptions.AccessDeniedException;
import com.contatodo.shared.exceptions.InsufficientStockException;
import com.contatodo.shared.exceptions.InvalidRequestException;
import com.contatodo.shared.exceptions.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link SaleService} covering stock and profit rules.
 */
@ExtendWith(MockitoExtension.class)
class SaleServiceTest {

    @Mock
    private SaleRepository saleRepository;

    @Mock
    private ExpenseRepository expenseRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private DealRepository dealRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SaleValidator saleValidator;

    @Mock
    private UnitOfMeasureRepository unitOfMeasureRepository;

    private UnitOfMeasureValidator unitOfMeasureValidator;

    @Mock
    private SaleMapper saleMapper;

    @Mock
    private DealMapper dealMapper;

    @Mock
    private AuthenticatedUserProvider authenticatedUserProvider;

    @Mock
    private CompanyService companyService;

    @Mock
    private CompanyContextProvider companyContextProvider;

    @Mock
    private ModulePermissionChecker modulePermissionChecker;

    private SaleService saleService;

    @BeforeEach
    void setUp() {
        unitOfMeasureValidator = new UnitOfMeasureValidator(unitOfMeasureRepository);
        lenient().when(saleRepository.nextSaleNumber(any())).thenReturn(1L);
        saleService = new SaleService(
                saleRepository, expenseRepository, productRepository, dealRepository, userRepository,
                saleValidator, unitOfMeasureValidator, unitOfMeasureRepository,
                new PackConversionService(), saleMapper, dealMapper,
                authenticatedUserProvider, companyService, companyContextProvider,
                new ReadThroughCache(new ConcurrentMapCacheManager()), modulePermissionChecker
        );
    }

    private Product productWithStock(int stock) {
        return productWithStock("product-1", stock);
    }

    private Product productWithStock(String id, int stock) {
        return Product.builder()
                .id(id)
                .name("Cafe")
                .stock(stock)
                .code("1")
                .realCost(10.0)
                .unitRealCost(10.0)
                .unitPublicCost(15.0)
                .isActive(true)
                .byUserOid("user-1")
                .build();
    }

    private Product productWithBranch(int stock, int branchQuantity) {
        return Product.builder()
                .id("product-1")
                .name("Cafe")
                .stock(stock)
                .code("1")
                .realCost(10.0)
                .unitRealCost(10.0)
                .unitPublicCost(15.0)
                .isActive(true)
                .byUserOid("user-1")
                .branches(List.of(new ProductBranch("branch-1", "Centro", branchQuantity)))
                .build();
    }

    private Product productWithPack(int stock, int packSize) {
        return Product.builder()
                .id("product-1")
                .name("Cafe")
                .packSize(packSize)
                .stock(stock)
                .code("1")
                .realCost(10.0)
                .unitRealCost(10.0)
                .unitPublicCost(15.0)
                .isActive(true)
                .byUserOid("user-1")
                .build();
    }

    private CreateSaleProductRequest productRequest(String productOid, int quantity, Double partialPrice) {
        CreateSaleProductRequest product = new CreateSaleProductRequest();
        product.setProductOid(productOid);
        product.setQuantity(quantity);
        product.setUnitOfMeasureOid("uom-1");
        product.setPartialPrice(partialPrice);
        return product;
    }

    private CreateSalePaymentMethodRequest paymentMethodRequest(String oid, String name, Double amount) {
        CreateSalePaymentMethodRequest paymentMethod = new CreateSalePaymentMethodRequest();
        paymentMethod.setOid(oid);
        paymentMethod.setName(name);
        paymentMethod.setAmount(amount);
        return paymentMethod;
    }

    private CreateSaleRequest saleRequest(Double partialPrice) {
        CreateSaleRequest request = new CreateSaleRequest();
        request.setProducts(List.of(productRequest("product-1", 2, partialPrice)));
        request.setNotes(null);
        return request;
    }

    private UnitOfMeasure unitOfMeasure(boolean isPack) {
        return UnitOfMeasure.builder()
                .id("uom-1")
                .name("Kilogramo")
                .abrev("kg")
                .companyOid("company-1")
                .isActive(true)
                .isDeleted(false)
                .isPack(isPack)
                .build();
    }

    private SaleProduct storedLine(String productOid, String unitOid) {
        return SaleProduct.builder()
                .productOid(productOid)
                .productName("Cafe")
                .quantity(1)
                .unitOfMeasureOid(unitOid)
                .partialPrice(20.0)
                .build();
    }

    private Sale storedSale(String productOid, String unitOid) {
        return Sale.builder()
                .products(List.of(storedLine(productOid, unitOid)))
                .byUserOid("user-1")
                .build();
    }

    private void stubAuthenticatedContext() {
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("user-1");
        when(userRepository.findById("user-1")).thenReturn(Optional.of(
                User.builder().id("user-1").userName("david").email("d@example.com").password("x").name("D").build()
        ));
    }

    private void stubCompany(CompanyOid companyOid) {
        when(companyService.resolveRequiredCompanyOid(any())).thenReturn(companyOid);
    }

    private void stubValidUnit() {
        when(unitOfMeasureRepository.findActiveByCompanyAndOid(CompanyOid.of("company-1"), "uom-1"))
                .thenReturn(Optional.of(unitOfMeasure(false)));
    }

    private void stubPackUnit() {
        when(unitOfMeasureRepository.findActiveByCompanyAndOid(CompanyOid.of("company-1"), "uom-1"))
                .thenReturn(Optional.of(unitOfMeasure(true)));
    }

    @Test
    void createSaleRejectsSaleWithoutStock() {
        stubAuthenticatedContext();
        stubCompany(CompanyOid.of("company-1"));
        when(productRepository.findByIdAndCompany(CompanyOid.of("company-1"), "product-1"))
                .thenReturn(Optional.of(productWithStock(0)));
        stubValidUnit();

        InsufficientStockException exception = assertThrows(
                InsufficientStockException.class,
                () -> saleService.createSale(saleRequest(40.0))
        );
        assertEquals(SaleConstants.PRODUCT_OUT_OF_STOCK, exception.getMessage());
        verify(saleRepository, never()).save(any());
        verify(productRepository, never()).save(any());
    }

    @Test
    void createSaleRejectsUnknownProduct() {
        stubAuthenticatedContext();
        stubCompany(CompanyOid.of("company-1"));
        when(productRepository.findByIdAndCompany(CompanyOid.of("company-1"), "product-1")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> saleService.createSale(saleRequest(40.0)));
        verify(saleRepository, never()).save(any());
    }

    @Test
    void createSaleLooksTheProductUpInsideTheResolvedCompany() {
        stubAuthenticatedContext();
        when(companyService.resolveRequiredCompanyOid("param-company")).thenReturn(CompanyOid.of("company-1"));
        when(productRepository.findByIdAndCompany(CompanyOid.of("company-1"), "product-1"))
                .thenReturn(Optional.of(productWithStock(5)));
        stubValidUnit();
        when(saleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(saleMapper.toResponse(any())).thenReturn(new SaleResponse());

        CreateSaleRequest request = saleRequest(40.0);
        request.setCompanyOid("param-company");
        saleService.createSale(request);

        verify(companyService).resolveRequiredCompanyOid("param-company");
        verify(productRepository).findByIdAndCompany(CompanyOid.of("company-1"), "product-1");
    }

    @Test
    void createSaleRejectsAProductOwnedByAnotherCompany() {
        stubAuthenticatedContext();
        stubCompany(CompanyOid.of("company-1"));
        when(productRepository.findByIdAndCompany(CompanyOid.of("company-1"), "product-1")).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> saleService.createSale(saleRequest(40.0))
        );

        assertEquals(SaleConstants.PRODUCT_NOT_FOUND, exception.getMessage());
        verify(productRepository, never()).findById("product-1");
        verify(saleRepository, never()).save(any());
        verify(productRepository, never()).save(any());
    }

    @Test
    void createSaleRejectsASaleWithoutSessionCompanyNorParameter() {
        stubAuthenticatedContext();
        when(companyService.resolveRequiredCompanyOid(any())).thenThrow(
                new ResourceNotFoundException(AuthConstants.COMPANY_CONTEXT_REQUIRED)
        );

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> saleService.createSale(saleRequest(40.0))
        );

        assertEquals(AuthConstants.COMPANY_CONTEXT_REQUIRED, exception.getMessage());
        verify(productRepository, never()).findByIdAndCompany(any(), any());
        verify(saleRepository, never()).save(any());
    }

    @Test
    void getTodaySalesDelegatesCompanyResolutionAndQueriesWithTheResult() {
        when(companyService.resolveReadCompanyOid("param-company")).thenReturn(CompanyOid.of("resolved-company"));
        when(saleRepository.findBySaleDate(eq(CompanyOid.of("resolved-company")), any(), eq(SaleBranchFilter.all()))).thenReturn(List.of());
        when(saleMapper.toResponseListWithDetails(any(), any(), any(), any())).thenReturn(List.of());

        saleService.getTodaySales("param-company");

        verify(companyService).resolveReadCompanyOid("param-company");
        verify(saleRepository).findBySaleDate(eq(CompanyOid.of("resolved-company")), any(), eq(SaleBranchFilter.all()));
    }

    @Test
    void getTodaySalesJoinsTheActiveUnitOfMeasureName() {
        CompanyOid companyOid = CompanyOid.of("company-1");
        Sale sale = storedSale("product-1", "uom-1");
        when(companyService.resolveReadCompanyOid(any())).thenReturn(companyOid);
        when(saleRepository.findBySaleDate(eq(companyOid), any(), eq(SaleBranchFilter.all()))).thenReturn(List.of(sale));
        when(productRepository.findByIds(companyOid, java.util.Set.of("product-1"))).thenReturn(List.of(
                productWithStock("product-1", 5)
        ));
        when(unitOfMeasureRepository.findActiveByCompany(companyOid)).thenReturn(List.of(
                UnitOfMeasure.builder()
                        .id("uom-1")
                        .name("Kilogramo")
                        .abrev("kg")
                        .companyOid("company-1")
                        .isActive(true)
                        .isDeleted(false)
                        .build()
        ));
        when(saleMapper.toResponseListWithDetails(any(), any(), any(), any())).thenReturn(List.of(new SaleResponse()));

        saleService.getTodaySales(null);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, UnitOfMeasure>> unitsCaptor = ArgumentCaptor.forClass(Map.class);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Product>> productsCaptor = ArgumentCaptor.forClass(Map.class);
        verify(saleMapper).toResponseListWithDetails(eq(List.of(sale)), unitsCaptor.capture(), productsCaptor.capture(), any());
        assertEquals("Kilogramo", unitsCaptor.getValue().get("uom-1").getName());
        assertEquals("Cafe", productsCaptor.getValue().get("product-1").getName());
    }

    @Test
    void getTodaySalesJoinsOnlyThePromotionsOfReferencedProducts() {
        CompanyOid companyOid = CompanyOid.of("company-1");
        Sale sale = storedSale("product-1", "uom-1");
        Deal referencedDeal = Deal.builder()
                .id("deal-1")
                .productOid("product-1")
                .unitOfMeasureOid("uom-1")
                .quantity(2.0)
                .price(25.0)
                .companyOid("company-1")
                .isActive(true)
                .isDelete(false)
                .build();
        Deal unrelatedDeal = Deal.builder()
                .id("deal-2")
                .productOid("product-9")
                .unitOfMeasureOid("uom-1")
                .quantity(3.0)
                .price(10.0)
                .companyOid("company-1")
                .isActive(true)
                .isDelete(false)
                .build();
        DealResponse promotion = new DealResponse();
        promotion.setId("deal-1");
        when(companyService.resolveReadCompanyOid(any())).thenReturn(companyOid);
        when(saleRepository.findBySaleDate(eq(companyOid), any(), eq(SaleBranchFilter.all()))).thenReturn(List.of(sale));
        when(dealRepository.findActiveNotDeletedByCompany(companyOid))
                .thenReturn(List.of(referencedDeal, unrelatedDeal));
        when(dealMapper.toResponse(referencedDeal)).thenReturn(promotion);
        when(saleMapper.toResponseListWithDetails(any(), any(), any(), any())).thenReturn(List.of(new SaleResponse()));

        saleService.getTodaySales(null);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, List<DealResponse>>> promotionsCaptor = ArgumentCaptor.forClass(Map.class);
        verify(saleMapper).toResponseListWithDetails(
                eq(List.of(sale)), any(), any(), promotionsCaptor.capture());
        assertEquals(Map.of("product-1", List.of(promotion)), promotionsCaptor.getValue());
        verify(dealMapper, never()).toResponse(unrelatedDeal);
    }

    @Test
    void getTodaySalesDoesNotQueryUnitsForLegacySalesWithoutUnit() {
        CompanyOid companyOid = CompanyOid.of("company-1");
        Sale sale = storedSale("product-1", null);
        when(companyService.resolveReadCompanyOid(any())).thenReturn(companyOid);
        when(saleRepository.findBySaleDate(eq(companyOid), any(), eq(SaleBranchFilter.all()))).thenReturn(List.of(sale));
        when(saleMapper.toResponseListWithDetails(any(), any(), any(), any())).thenReturn(List.of(new SaleResponse()));

        saleService.getTodaySales(null);

        verify(unitOfMeasureRepository, never()).findActiveByCompany(any());
    }

    @Test
    void getTodaySalesPropagatesAnUnresolvableCompany() {
        when(companyService.resolveReadCompanyOid(any())).thenThrow(
                new ResourceNotFoundException(AuthConstants.COMPANY_CONTEXT_REQUIRED)
        );

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> saleService.getTodaySales("anything")
        );

        assertEquals(AuthConstants.COMPANY_CONTEXT_REQUIRED, exception.getMessage());
        verify(saleRepository, never()).findBySaleDate(any(), any(), any());
    }

    @Test
    void getSalesByDateRangeDelegatesCompanyResolutionAndQueriesWithTheResult() {
        when(companyService.resolveReadCompanyOid("param-company")).thenReturn(CompanyOid.of("param-company"));
        when(saleRepository.findBySaleDateBetween(eq(CompanyOid.of("param-company")), any(), any(), eq(SaleBranchFilter.all())))
                .thenReturn(List.of());
        when(saleMapper.toResponseListWithDetails(any(), any(), any(), any())).thenReturn(List.of());

        saleService.getSalesByDateRange("param-company", LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));

        verify(companyService).resolveReadCompanyOid("param-company");
        verify(saleRepository).findBySaleDateBetween(
                eq(CompanyOid.of("param-company")), any(), any(), eq(SaleBranchFilter.all()));
    }

    private Sale saleForHistoryPage(String id, LocalDateTime saleDate, Double totalSalePrice) {
        return Sale.builder()
                .id(id)
                .saleDate(saleDate)
                .totalSalePrice(totalSalePrice)
                .userOid("user-1")
                .products(List.of(storedLine("product-1", null)))
                .build();
    }

    private void verifyNoCursorPageQuery() {
        verify(saleRepository, never()).findCursorPageBySaleDateBetween(
                any(), any(), any(), any(), any(), any(), anyBoolean(),
                any(), any(), any(), anyInt(), anyBoolean());
    }

    @Test
    void getSalesHistoryPageRejectsSizeOutOfRange() {
        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> saleService.getSalesHistoryPage(
                        null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                        null, "date", "desc", null, "next", 0)
        );

        assertTrue(exception.getDetails().contains(SaleConstants.SALES_HISTORY_SIZE_INVALID));
        verifyNoCursorPageQuery();
    }

    @Test
    void getSalesHistoryPageRejectsInvalidSortDirectionAndNavigation() {
        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> saleService.getSalesHistoryPage(
                        null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                        null, "unknown", "sideways", null, "sideways", 10)
        );

        assertTrue(exception.getDetails().contains(SaleConstants.SALES_HISTORY_SORT_INVALID));
        assertTrue(exception.getDetails().contains(CursorConstants.DIRECTION_INVALID));
        verifyNoCursorPageQuery();
    }

    @Test
    void getSalesHistoryPageRejectsAMalformedCursor() {
        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> saleService.getSalesHistoryPage(
                        null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                        null, "date", "desc", "not-base64!!!", "next", 10)
        );

        assertTrue(exception.getDetails().contains(CursorConstants.CURSOR_INVALID));
        verifyNoCursorPageQuery();
    }

    @Test
    void getSalesHistoryPageRejectsACursorValueThatDoesNotMatchTheSort() {
        String totalCursor = CursorCodec.encode("not-a-number", "s1");
        InvalidRequestException totalException = assertThrows(
                InvalidRequestException.class,
                () -> saleService.getSalesHistoryPage(
                        null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                        null, "total", "desc", totalCursor, "next", 10)
        );
        assertTrue(totalException.getDetails().contains(CursorConstants.CURSOR_INVALID));

        String dateCursor = CursorCodec.encode("not-a-date", "s1");
        InvalidRequestException dateException = assertThrows(
                InvalidRequestException.class,
                () -> saleService.getSalesHistoryPage(
                        null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                        null, "date", "desc", dateCursor, "next", 10)
        );
        assertTrue(dateException.getDetails().contains(CursorConstants.CURSOR_INVALID));

        verifyNoCursorPageQuery();
    }

    @Test
    void getSalesHistoryPageDelegatesCompanyRangeFilterSortAndBuildsCursorMetadata() {
        CompanyOid companyOid = CompanyOid.of("param-company");
        LocalDateTime first = LocalDateTime.of(2026, 9, 10, 12, 0);
        List<Sale> fetched = List.of(
                saleForHistoryPage("s3", first, 300.0),
                saleForHistoryPage("s2", first.minusMinutes(1), 200.0),
                saleForHistoryPage("s1", first.minusMinutes(2), 100.0)
        );
        when(companyService.resolveReadCompanyOid("param-company")).thenReturn(companyOid);
        when(productRepository.findByIds(eq(companyOid), any())).thenReturn(List.of());
        when(saleRepository.findCursorPageBySaleDateBetween(
                eq(companyOid), any(), any(), eq(SaleBranchFilter.all()), eq("cafe"), eq("total"), eq(false),
                isNull(), isNull(), isNull(), eq(3), eq(true)))
                .thenReturn(fetched);
        when(saleMapper.toResponseListWithDetails(any(), any(), any(), any()))
                .thenReturn(List.of(new SaleResponse(), new SaleResponse()));

        CursorPageResponse<SaleResponse> response = saleService.getSalesHistoryPage(
                "param-company", LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                " Cafe ", "total", "desc", null, "next", 2);

        verify(companyService).resolveReadCompanyOid("param-company");
        verify(saleRepository).findCursorPageBySaleDateBetween(
                eq(companyOid),
                eq(LocalDateTime.of(2026, 9, 1, 0, 0, 0)),
                eq(LocalDateTime.of(2026, 9, 30, 23, 59, 59)),
                eq(SaleBranchFilter.all()),
                eq("cafe"),
                eq("total"),
                eq(false),
                isNull(),
                isNull(),
                isNull(),
                eq(3),
                eq(true)
        );
        assertEquals(2, response.getContent().size());
        assertEquals(2, response.getSize());
        assertTrue(response.isHasNext());
        assertFalse(response.isHasPrevious());
        assertNotNull(response.getNextCursor());
        assertNull(response.getPreviousCursor());
    }

    @Test
    void getSalesHistoryPageMovesBackwardsFromTheDecodedDateCursor() {
        CompanyOid companyOid = CompanyOid.of("company-1");
        LocalDateTime boundary = LocalDateTime.of(2026, 9, 10, 12, 0);
        String cursor = CursorCodec.encode(boundary.toString(), "s5");
        when(companyService.resolveReadCompanyOid(any())).thenReturn(companyOid);
        when(productRepository.findByIds(eq(companyOid), any())).thenReturn(List.of());
        when(saleRepository.findCursorPageBySaleDateBetween(
                eq(companyOid), any(), any(), eq(SaleBranchFilter.all()), any(), eq("date"), eq(false),
                isNull(), eq(boundary), eq("s5"), eq(3), eq(false)))
                .thenReturn(List.of(
                        saleForHistoryPage("s6", boundary.plusMinutes(1), 60.0),
                        saleForHistoryPage("s7", boundary.plusMinutes(2), 70.0)
                ));
        when(saleMapper.toResponseListWithDetails(any(), any(), any(), any()))
                .thenReturn(List.of(new SaleResponse(), new SaleResponse()));

        CursorPageResponse<SaleResponse> response = saleService.getSalesHistoryPage(
                null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                null, "date", "desc", cursor, "previous", 2);

        assertTrue(response.isHasNext());
        assertFalse(response.isHasPrevious());
        assertNotNull(response.getNextCursor());
        assertNull(response.getPreviousCursor());
        verify(saleRepository).findCursorPageBySaleDateBetween(
                eq(companyOid), any(), any(), eq(SaleBranchFilter.all()), any(), eq("date"), eq(false),
                isNull(), eq(boundary), eq("s5"), eq(3), eq(false));
    }

    @Test
    void getSalesHistoryPageDecodesTheTotalCursorWhenSortingByTotal() {
        CompanyOid companyOid = CompanyOid.of("company-1");
        String cursor = CursorCodec.encode("250.5", "s9");
        when(companyService.resolveReadCompanyOid(any())).thenReturn(companyOid);
        when(saleRepository.findCursorPageBySaleDateBetween(
                eq(companyOid), any(), any(), eq(SaleBranchFilter.all()), any(), eq("total"), eq(true),
                eq(250.5), isNull(), eq("s9"), eq(11), eq(true)))
                .thenReturn(List.of());
        when(saleMapper.toResponseListWithDetails(any(), any(), any(), any())).thenReturn(List.of());

        saleService.getSalesHistoryPage(
                null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                null, "total", "asc", cursor, "next", 10);

        verify(saleRepository).findCursorPageBySaleDateBetween(
                eq(companyOid), any(), any(), eq(SaleBranchFilter.all()), any(), eq("total"), eq(true),
                eq(250.5), isNull(), eq("s9"), eq(11), eq(true));
    }

    @Test
    void getSalesHistoryPageServesRepeatedIdenticalReadsFromCache() {
        CompanyOid companyOid = CompanyOid.of("company-1");
        when(companyService.resolveReadCompanyOid(any())).thenReturn(companyOid);
        when(saleRepository.findCursorPageBySaleDateBetween(
                eq(companyOid), any(), any(), eq(SaleBranchFilter.all()), any(), any(), anyBoolean(),
                any(), any(), any(), anyInt(), anyBoolean()))
                .thenReturn(List.of());
        when(saleMapper.toResponseListWithDetails(any(), any(), any(), any())).thenReturn(List.of());

        saleService.getSalesHistoryPage(
                null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                " Cafe ", "date", "asc", null, "next", 10);
        saleService.getSalesHistoryPage(
                null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                "cafe", "date", "asc", null, "next", 10);

        verify(saleRepository, times(1)).findCursorPageBySaleDateBetween(
                eq(companyOid), any(), any(), eq(SaleBranchFilter.all()), any(), any(), anyBoolean(),
                any(), any(), any(), anyInt(), anyBoolean());
    }

    @Test
    void getSalesHistoryPagePropagatesAnUnresolvableCompany() {
        when(companyService.resolveReadCompanyOid(any())).thenThrow(
                new ResourceNotFoundException(AuthConstants.COMPANY_CONTEXT_REQUIRED)
        );

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> saleService.getSalesHistoryPage(
                        null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                        null, null, null, null, null, 10)
        );

        assertEquals(AuthConstants.COMPANY_CONTEXT_REQUIRED, exception.getMessage());
        verifyNoCursorPageQuery();
    }

    @Test
    void createSalePlacesSaleAndDecreasesStock() {
        stubAuthenticatedContext();
        stubCompany(CompanyOid.of("company-1"));
        when(productRepository.findByIdAndCompany(CompanyOid.of("company-1"), "product-1"))
                .thenReturn(Optional.of(productWithStock(5)));
        stubValidUnit();
        when(saleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        SaleResponse expected = new SaleResponse();
        when(saleMapper.toResponse(any())).thenReturn(expected);

        SaleResponse response = saleService.createSale(saleRequest(40.0));

        ArgumentCaptor<Sale> saleCaptor = ArgumentCaptor.forClass(Sale.class);
        verify(productRepository).save(any());
        verify(saleRepository).save(saleCaptor.capture());
        assertEquals(
                List.of("product-1"),
                saleCaptor.getValue().getProducts().stream().map(line -> line.getProductOid()).toList()
        );
        assertEquals("uom-1", saleCaptor.getValue().getProducts().get(0).getUnitOfMeasureOid());
        assertEquals(2, saleCaptor.getValue().getProducts().get(0).getQuantity());
        assertEquals("user-1", saleCaptor.getValue().getUserOid());
        assertEquals(expected, response);
    }

    @Test
    void createSaleUsesTheAtomicallyReservedNumberWithoutReadingTheDay() {
        stubAuthenticatedContext();
        stubCompany(CompanyOid.of("company-1"));
        when(productRepository.findByIdAndCompany(CompanyOid.of("company-1"), "product-1"))
                .thenReturn(Optional.of(productWithStock(5)));
        stubValidUnit();
        when(saleRepository.nextSaleNumber(any())).thenReturn(42L);
        when(saleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(saleMapper.toResponse(any())).thenReturn(new SaleResponse());

        saleService.createSale(saleRequest(40.0));

        ArgumentCaptor<Sale> saleCaptor = ArgumentCaptor.forClass(Sale.class);
        verify(saleRepository).save(saleCaptor.capture());
        assertEquals(42L, saleCaptor.getValue().getSaleNumber());
        verify(saleRepository, never()).findBySaleDateBetween(any(), any(), any(), any());
    }

    @Test
    void createSalePersistsTheRequestedPaymentMethods() {
        stubAuthenticatedContext();
        stubCompany(CompanyOid.of("company-1"));
        when(productRepository.findByIdAndCompany(CompanyOid.of("company-1"), "product-1"))
                .thenReturn(Optional.of(productWithStock(5)));
        stubValidUnit();
        when(saleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(saleMapper.toResponse(any())).thenReturn(new SaleResponse());

        CreateSaleRequest request = saleRequest(40.0);
        request.setPaymentMethods(List.of(
                paymentMethodRequest("pm-1", "Cash", 15.0),
                paymentMethodRequest("pm-2", "Card", 25.0)
        ));
        saleService.createSale(request);

        ArgumentCaptor<Sale> saleCaptor = ArgumentCaptor.forClass(Sale.class);
        verify(saleRepository).save(saleCaptor.capture());
        assertEquals(2, saleCaptor.getValue().getPaymentMethods().size());
        assertEquals("pm-1", saleCaptor.getValue().getPaymentMethods().get(0).getOid());
        assertEquals("Cash", saleCaptor.getValue().getPaymentMethods().get(0).getName());
        assertEquals(15.0, saleCaptor.getValue().getPaymentMethods().get(0).getAmount());
        assertEquals("pm-2", saleCaptor.getValue().getPaymentMethods().get(1).getOid());
        assertEquals("Card", saleCaptor.getValue().getPaymentMethods().get(1).getName());
        assertEquals(25.0, saleCaptor.getValue().getPaymentMethods().get(1).getAmount());
    }

    @Test
    void createSaleWithBranchDecreasesStockAndBranchQuantity() {
        stubAuthenticatedContext();
        stubCompany(CompanyOid.of("company-1"));
        when(productRepository.findByIdAndCompany(CompanyOid.of("company-1"), "product-1"))
                .thenReturn(Optional.of(productWithBranch(5, 4)));
        stubValidUnit();
        when(saleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(saleMapper.toResponse(any())).thenReturn(new SaleResponse());

        CreateSaleRequest request = saleRequest(40.0);
        request.setBranchOid("branch-1");

        saleService.createSale(request);

        ArgumentCaptor<Product> productCaptor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(productCaptor.capture());
        assertEquals(3, productCaptor.getValue().getStock());
        assertEquals(
                List.of(new ProductBranch("branch-1", "Centro", 2)),
                productCaptor.getValue().getBranches()
        );
    }

    @Test
    void createSaleWithoutBranchKeepsBranchQuantities() {
        stubAuthenticatedContext();
        stubCompany(CompanyOid.of("company-1"));
        when(productRepository.findByIdAndCompany(CompanyOid.of("company-1"), "product-1"))
                .thenReturn(Optional.of(productWithBranch(5, 4)));
        stubValidUnit();
        when(saleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(saleMapper.toResponse(any())).thenReturn(new SaleResponse());

        saleService.createSale(saleRequest(40.0));

        ArgumentCaptor<Product> productCaptor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(productCaptor.capture());
        assertEquals(3, productCaptor.getValue().getStock());
        assertEquals(
                List.of(new ProductBranch("branch-1", "Centro", 4)),
                productCaptor.getValue().getBranches()
        );
    }

    @Test
    void createSaleWithBranchAccumulatesRepeatedProductLines() {
        stubAuthenticatedContext();
        stubCompany(CompanyOid.of("company-1"));
        when(productRepository.findByIdAndCompany(CompanyOid.of("company-1"), "product-1"))
                .thenReturn(Optional.of(productWithBranch(10, 10)));
        stubValidUnit();
        when(saleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(saleMapper.toResponse(any())).thenReturn(new SaleResponse());

        CreateSaleRequest request = new CreateSaleRequest();
        request.setBranchOid("branch-1");
        request.setProducts(List.of(
                productRequest("product-1", 2, 40.0),
                productRequest("product-1", 3, 60.0)
        ));

        saleService.createSale(request);

        ArgumentCaptor<Product> productCaptor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(productCaptor.capture());
        assertEquals(5, productCaptor.getValue().getStock());
        assertEquals(
                List.of(new ProductBranch("branch-1", "Centro", 5)),
                productCaptor.getValue().getBranches()
        );
        verify(productRepository, org.mockito.Mockito.times(1))
                .findByIdAndCompany(CompanyOid.of("company-1"), "product-1");
    }

    @Test
    void createSaleWithBranchUsesBaseUnitsForPackQuantities() {
        stubAuthenticatedContext();
        stubCompany(CompanyOid.of("company-1"));
        when(productRepository.findByIdAndCompany(CompanyOid.of("company-1"), "product-1"))
                .thenReturn(Optional.of(Product.builder()
                        .id("product-1")
                        .name("Cafe")
                        .packSize(12)
                        .stock(30)
                        .code("1")
                        .realCost(10.0)
                        .unitRealCost(10.0)
                        .unitPublicCost(15.0)
                        .isActive(true)
                        .byUserOid("user-1")
                        .branches(List.of(new ProductBranch("branch-1", "Centro", 30)))
                        .build()));
        stubPackUnit();
        when(saleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(saleMapper.toResponse(any())).thenReturn(new SaleResponse());

        CreateSaleRequest request = saleRequest(300.0);
        request.setBranchOid("branch-1");

        saleService.createSale(request);

        ArgumentCaptor<Product> productCaptor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(productCaptor.capture());
        assertEquals(6, productCaptor.getValue().getStock());
        assertEquals(
                List.of(new ProductBranch("branch-1", "Centro", 6)),
                productCaptor.getValue().getBranches()
        );
    }

    @Test
    void createSaleWithBranchRejectsAProductWithoutBranches() {
        stubAuthenticatedContext();
        stubCompany(CompanyOid.of("company-1"));
        when(productRepository.findByIdAndCompany(CompanyOid.of("company-1"), "product-1"))
                .thenReturn(Optional.of(productWithStock(5)));
        stubValidUnit();

        CreateSaleRequest request = saleRequest(40.0);
        request.setBranchOid("branch-1");

        com.contatodo.domain.exception.InvalidEntityStateException exception = assertThrows(
                com.contatodo.domain.exception.InvalidEntityStateException.class,
                () -> saleService.createSale(request)
        );

        assertEquals(SaleConstants.PRODUCT_WITHOUT_BRANCHES, exception.getMessage());
        verify(productRepository, never()).save(any());
        verify(saleRepository, never()).save(any());
    }

    @Test
    void createSaleWithBranchRejectsAnUnknownBranch() {
        stubAuthenticatedContext();
        stubCompany(CompanyOid.of("company-1"));
        when(productRepository.findByIdAndCompany(CompanyOid.of("company-1"), "product-1"))
                .thenReturn(Optional.of(productWithBranch(5, 4)));
        stubValidUnit();

        CreateSaleRequest request = saleRequest(40.0);
        request.setBranchOid("branch-missing");

        com.contatodo.domain.exception.InvalidEntityStateException exception = assertThrows(
                com.contatodo.domain.exception.InvalidEntityStateException.class,
                () -> saleService.createSale(request)
        );

        assertEquals(SaleConstants.PRODUCT_BRANCH_NOT_ASSIGNED, exception.getMessage());
        verify(productRepository, never()).save(any());
        verify(saleRepository, never()).save(any());
    }

    @Test
    void createSaleWithBranchRejectsInsufficientBranchStock() {
        stubAuthenticatedContext();
        stubCompany(CompanyOid.of("company-1"));
        when(productRepository.findByIdAndCompany(CompanyOid.of("company-1"), "product-1"))
                .thenReturn(Optional.of(productWithBranch(10, 1)));
        stubValidUnit();

        CreateSaleRequest request = saleRequest(40.0);
        request.setBranchOid("branch-1");

        InsufficientStockException exception = assertThrows(
                InsufficientStockException.class,
                () -> saleService.createSale(request)
        );

        assertEquals(SaleConstants.INSUFFICIENT_BRANCH_STOCK, exception.getMessage());
        verify(productRepository, never()).save(any());
        verify(saleRepository, never()).save(any());
    }

    @Test
    void createSaleWithMatchingSessionBranchProceeds() {
        stubAuthenticatedContext();
        stubCompany(CompanyOid.of("company-1"));
        when(companyContextProvider.currentBranchOid()).thenReturn(Optional.of("branch-1"));
        when(productRepository.findByIdAndCompany(CompanyOid.of("company-1"), "product-1"))
                .thenReturn(Optional.of(productWithBranch(5, 4)));
        stubValidUnit();
        when(saleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(saleMapper.toResponse(any())).thenReturn(new SaleResponse());

        CreateSaleRequest request = saleRequest(40.0);
        request.setBranchOid("branch-1");

        saleService.createSale(request);

        ArgumentCaptor<Product> productCaptor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(productCaptor.capture());
        assertEquals(3, productCaptor.getValue().getStock());
        assertEquals(
                List.of(new ProductBranch("branch-1", "Centro", 2)),
                productCaptor.getValue().getBranches()
        );
    }

    @Test
    void createSaleWithMismatchedSessionBranchIsRejected() {
        stubAuthenticatedContext();
        stubCompany(CompanyOid.of("company-1"));
        when(companyContextProvider.currentBranchOid()).thenReturn(Optional.of("branch-1"));

        CreateSaleRequest request = saleRequest(40.0);
        request.setBranchOid("branch-2");

        AccessDeniedException exception = assertThrows(
                AccessDeniedException.class,
                () -> saleService.createSale(request)
        );

        assertEquals(SaleConstants.BRANCH_MISMATCH, exception.getMessage());
        verify(productRepository, never()).findByIdAndCompany(any(), any());
        verify(productRepository, never()).save(any());
        verify(saleRepository, never()).save(any());
    }

    @Test
    void createSaleWithSessionBranchAndMissingRequestBranchIsRejected() {
        stubAuthenticatedContext();
        stubCompany(CompanyOid.of("company-1"));
        when(companyContextProvider.currentBranchOid()).thenReturn(Optional.of("branch-1"));

        AccessDeniedException exception = assertThrows(
                AccessDeniedException.class,
                () -> saleService.createSale(saleRequest(40.0))
        );

        assertEquals(SaleConstants.BRANCH_MISMATCH, exception.getMessage());
        verify(productRepository, never()).findByIdAndCompany(any(), any());
        verify(saleRepository, never()).save(any());
    }

    @Test
    void createSaleAcceptsEveryProductLineInTheSameSale() {
        stubAuthenticatedContext();
        stubCompany(CompanyOid.of("company-1"));
        when(productRepository.findByIdAndCompany(CompanyOid.of("company-1"), "product-1"))
                .thenReturn(Optional.of(productWithStock("product-1", 5)));
        Product secondProduct = Product.builder()
                .id("product-2")
                .name("Azucar")
                .stock(5)
                .code("2")
                .realCost(5.0)
                .unitRealCost(5.0)
                .unitPublicCost(8.0)
                .isActive(true)
                .byUserOid("user-1")
                .build();
        when(productRepository.findByIdAndCompany(CompanyOid.of("company-1"), "product-2"))
                .thenReturn(Optional.of(secondProduct));
        stubValidUnit();
        when(saleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(saleMapper.toResponse(any())).thenReturn(new SaleResponse());

        CreateSaleRequest request = new CreateSaleRequest();
        request.setProducts(List.of(
                productRequest("product-1", 2, 40.0),
                productRequest("product-2", 3, 20.0)
        ));

        saleService.createSale(request);

        ArgumentCaptor<Sale> saleCaptor = ArgumentCaptor.forClass(Sale.class);
        verify(saleRepository).save(saleCaptor.capture());
        Sale sale = saleCaptor.getValue();
        assertEquals(
                List.of("product-1", "product-2"),
                sale.getProducts().stream().map(line -> line.getProductOid()).toList()
        );
        assertEquals(35.0, sale.getTotalCost());
        assertEquals(60.0, sale.getTotalSalePrice());
        org.mockito.Mockito.verify(productRepository, org.mockito.Mockito.times(2)).save(any());
    }

    @Test
    void createSaleAccumulatesRepeatedProductLinesBeforeSavingStock() {
        stubAuthenticatedContext();
        stubCompany(CompanyOid.of("company-1"));
        when(productRepository.findByIdAndCompany(CompanyOid.of("company-1"), "product-1"))
                .thenReturn(Optional.of(productWithStock(10)));
        stubValidUnit();
        when(saleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(saleMapper.toResponse(any())).thenReturn(new SaleResponse());

        CreateSaleRequest request = new CreateSaleRequest();
        request.setProducts(List.of(
                productRequest("product-1", 2, 40.0),
                productRequest("product-1", 3, 60.0)
        ));

        saleService.createSale(request);

        ArgumentCaptor<Product> productCaptor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(productCaptor.capture());
        assertEquals(5, productCaptor.getValue().getStock());
        verify(productRepository, org.mockito.Mockito.times(1))
                .findByIdAndCompany(CompanyOid.of("company-1"), "product-1");
    }

    @Test
    void createSaleStoresThePackQuantityInBaseUnits() {
        stubAuthenticatedContext();
        stubCompany(CompanyOid.of("company-1"));
        when(productRepository.findByIdAndCompany(CompanyOid.of("company-1"), "product-1"))
                .thenReturn(Optional.of(productWithPack(30, 12)));
        stubPackUnit();
        when(saleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(saleMapper.toResponse(any())).thenReturn(new SaleResponse());

        saleService.createSale(saleRequest(300.0));

        ArgumentCaptor<Product> productCaptor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(productCaptor.capture());
        assertEquals(6, productCaptor.getValue().getStock());

        ArgumentCaptor<Sale> saleCaptor = ArgumentCaptor.forClass(Sale.class);
        verify(saleRepository).save(saleCaptor.capture());
        assertEquals(24, saleCaptor.getValue().getProducts().get(0).getQuantity());
        assertEquals(240.0, saleCaptor.getValue().getTotalCost());
        assertEquals("uom-1", saleCaptor.getValue().getProducts().get(0).getUnitOfMeasureOid());
    }

    @Test
    void createSaleUsesTheProductPackSizeWhenTheLineIsSoldByPack() {
        stubAuthenticatedContext();
        stubCompany(CompanyOid.of("company-1"));
        when(productRepository.findByIdAndCompany(CompanyOid.of("company-1"), "product-1"))
                .thenReturn(Optional.of(productWithPack(25, 10)));
        stubPackUnit();
        when(saleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(saleMapper.toResponse(any())).thenReturn(new SaleResponse());

        saleService.createSale(saleRequest(240.0));

        ArgumentCaptor<Product> productCaptor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(productCaptor.capture());
        assertEquals(5, productCaptor.getValue().getStock());

        ArgumentCaptor<Sale> saleCaptor = ArgumentCaptor.forClass(Sale.class);
        verify(saleRepository).save(saleCaptor.capture());
        assertEquals(20, saleCaptor.getValue().getProducts().get(0).getQuantity());
    }

    @Test
    void createSaleRejectsAPackQuantityWithoutPackSize() {
        stubAuthenticatedContext();
        stubCompany(CompanyOid.of("company-1"));
        when(productRepository.findByIdAndCompany(CompanyOid.of("company-1"), "product-1"))
                .thenReturn(Optional.of(productWithStock(50)));
        stubPackUnit();

        CreateSaleRequest request = saleRequest(400.0);
        request.getProducts().get(0).setQuantity(4);

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> saleService.createSale(request)
        );

        assertTrue(exception.getDetails().contains(SaleConstants.SALE_PACK_SIZE_REQUIRED));
        verify(productRepository, never()).save(any());
        verify(saleRepository, never()).save(any());
    }

    @Test
    void createSaleRejectsAnUnprofitableSaleWithoutSavingStock() {
        stubAuthenticatedContext();
        stubCompany(CompanyOid.of("company-1"));
        when(productRepository.findByIdAndCompany(CompanyOid.of("company-1"), "product-1"))
                .thenReturn(Optional.of(productWithStock(5)));
        stubValidUnit();

        assertThrows(
                com.contatodo.shared.exceptions.SaleWithoutProfitException.class,
                () -> saleService.createSale(saleRequest(15.0))
        );

        verify(productRepository, never()).save(any());
        verify(saleRepository, never()).save(any());
    }

    @Test
    void createSaleRejectsAnUnknownUnitOfMeasure() {
        stubAuthenticatedContext();
        stubCompany(CompanyOid.of("company-1"));
        when(productRepository.findByIdAndCompany(CompanyOid.of("company-1"), "product-1"))
                .thenReturn(Optional.of(productWithStock(5)));
        when(unitOfMeasureRepository.findActiveByCompanyAndOid(CompanyOid.of("company-1"), "uom-missing"))
                .thenReturn(Optional.empty());

        CreateSaleRequest request = saleRequest(40.0);
        request.getProducts().get(0).setUnitOfMeasureOid("uom-missing");

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> saleService.createSale(request)
        );

        assertTrue(exception.getDetails().contains("Unit of measure not found: uom-missing"));
        verify(productRepository, never()).save(any());
        verify(saleRepository, never()).save(any());
    }

    private Sale saleWithTotals(Double totalCost, Double totalSalePrice) {
        return Sale.builder()
                .products(List.of(storedLine("product-1", "uom-1")))
                .byUserOid("user-1")
                .totalCost(totalCost)
                .totalSalePrice(totalSalePrice)
                .build();
    }

    private Expense expense(double amount) {
        return Expense.builder()
                .id("expense-1")
                .name("Papeleria")
                .byUserOid("user-1")
                .expenseDate(LocalDateTime.now())
                .amount(amount)
                .build();
    }

    @Test
    void getHistorySummaryComputesTotalsGrossAndNetProfitForTheSameCompanyAndRange() {
        CompanyOid companyOid = CompanyOid.of("company-1");
        LocalDate startDate = LocalDate.of(2026, 9, 1);
        LocalDate endDate = LocalDate.of(2026, 9, 30);
        when(companyService.resolveReadCompanyOid("param-company")).thenReturn(companyOid);
        when(saleRepository.findBySaleDateBetween(eq(companyOid), any(), any(), eq(SaleBranchFilter.all()))).thenReturn(List.of(
                saleWithTotals(8.0, 20.0),
                saleWithTotals(6.0, 12.0)
        ));
        when(expenseRepository.findActiveAndNotDeletedByCompanyAndDateRange(eq(companyOid), any(), any()))
                .thenReturn(List.of(expense(5.0), expense(10.0)));

        SaleHistorySummaryResponse summary = saleService.getHistorySummary(
                "param-company", startDate, endDate
        );

        assertEquals(2L, summary.getTotalSales());
        assertEquals(32.0, summary.getTotalRevenue());
        assertEquals(14.0, summary.getTotalCost());
        assertEquals(18.0, summary.getGrossProfit());
        assertEquals(15.0, summary.getTotalExpenses());
        assertEquals(3.0, summary.getNetProfit());

        verify(companyService).resolveReadCompanyOid("param-company");
        verify(saleRepository).findBySaleDateBetween(
                eq(companyOid),
                eq(LocalDateTime.of(2026, 9, 1, 0, 0, 0)),
                eq(LocalDateTime.of(2026, 9, 30, 23, 59, 59)),
                eq(SaleBranchFilter.all())
        );
        verify(expenseRepository).findActiveAndNotDeletedByCompanyAndDateRange(
                eq(companyOid),
                eq(LocalDateTime.of(2026, 9, 1, 0, 0, 0)),
                eq(LocalDateTime.of(2026, 9, 30, 23, 59, 59))
        );
    }

    @Test
    void getHistorySummaryServesRepeatedIdenticalReadsFromCache() {
        CompanyOid companyOid = CompanyOid.of("company-1");
        when(companyService.resolveReadCompanyOid(any())).thenReturn(companyOid);
        when(saleRepository.findBySaleDateBetween(eq(companyOid), any(), any(), eq(SaleBranchFilter.all()))).thenReturn(List.of());
        when(expenseRepository.findActiveAndNotDeletedByCompanyAndDateRange(eq(companyOid), any(), any()))
                .thenReturn(List.of());

        saleService.getHistorySummary(null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));
        saleService.getHistorySummary(null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));

        verify(saleRepository, times(1)).findBySaleDateBetween(
                eq(companyOid), any(), any(), eq(SaleBranchFilter.all()));
        verify(expenseRepository, times(1))
                .findActiveAndNotDeletedByCompanyAndDateRange(eq(companyOid), any(), any());
    }

    @Test
    void createSaleInvalidatesTheCachedHistorySummaryOfItsCompany() {
        CompanyOid companyOid = CompanyOid.of("company-1");
        when(companyService.resolveReadCompanyOid(any())).thenReturn(companyOid);
        when(companyService.resolveRequiredCompanyOid(any())).thenReturn(companyOid);
        when(saleRepository.findBySaleDateBetween(eq(companyOid), any(), any(), eq(SaleBranchFilter.all())))
                .thenReturn(List.of(saleWithTotals(8.0, 20.0)));
        when(expenseRepository.findActiveAndNotDeletedByCompanyAndDateRange(eq(companyOid), any(), any()))
                .thenReturn(List.of());

        SaleHistorySummaryResponse first = saleService.getHistorySummary(
                null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));
        assertEquals(20.0, first.getTotalRevenue());

        stubAuthenticatedContext();
        when(productRepository.findByIdAndCompany(companyOid, "product-1"))
                .thenReturn(Optional.of(productWithStock(5)));
        stubValidUnit();
        when(saleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(saleMapper.toResponse(any())).thenReturn(new SaleResponse());

        saleService.createSale(saleRequest(40.0));

        when(saleRepository.findBySaleDateBetween(eq(companyOid), any(), any(), eq(SaleBranchFilter.all())))
                .thenReturn(List.of(saleWithTotals(8.0, 20.0), saleWithTotals(6.0, 12.0)));
        SaleHistorySummaryResponse refreshed = saleService.getHistorySummary(
                null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));

        assertEquals(32.0, refreshed.getTotalRevenue());
    }

    @Test
    void getHistorySummaryReturnsZeroesWhenThereAreNoSalesNorExpenses() {
        CompanyOid companyOid = CompanyOid.of("company-1");
        when(companyService.resolveReadCompanyOid(any())).thenReturn(companyOid);
        when(saleRepository.findBySaleDateBetween(eq(companyOid), any(), any(), eq(SaleBranchFilter.all()))).thenReturn(List.of());
        when(expenseRepository.findActiveAndNotDeletedByCompanyAndDateRange(eq(companyOid), any(), any()))
                .thenReturn(List.of());

        SaleHistorySummaryResponse summary = saleService.getHistorySummary(
                null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30)
        );

        assertEquals(0L, summary.getTotalSales());
        assertEquals(0.0, summary.getTotalRevenue());
        assertEquals(0.0, summary.getTotalCost());
        assertEquals(0.0, summary.getGrossProfit());
        assertEquals(0.0, summary.getTotalExpenses());
        assertEquals(0.0, summary.getNetProfit());
    }

    @Test
    void getHistorySummaryPropagatesAnUnresolvableCompany() {
        when(companyService.resolveReadCompanyOid(any())).thenThrow(
                new ResourceNotFoundException(AuthConstants.COMPANY_CONTEXT_REQUIRED)
        );

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> saleService.getHistorySummary(null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30))
        );

        assertEquals(AuthConstants.COMPANY_CONTEXT_REQUIRED, exception.getMessage());
        verify(saleRepository, never()).findBySaleDateBetween(any(), any(), any(), any());
        verify(expenseRepository, never()).findActiveAndNotDeletedByCompanyAndDateRange(any(), any(), any());
    }

    @Test
    void getTodaySalesPrefersRequestedBranchOverTokenBranch() {
        CompanyOid companyOid = CompanyOid.of("resolved-company");
        when(companyService.resolveReadCompanyOid("param-company")).thenReturn(companyOid);
        when(saleRepository.findBySaleDate(eq(companyOid), any(), eq(SaleBranchFilter.byBranch("branch-req")))).thenReturn(List.of());

        saleService.getTodaySales("param-company", "  branch-req  ");

        verify(saleRepository).findBySaleDate(eq(companyOid), eq(LocalDate.now()), eq(SaleBranchFilter.byBranch("branch-req")));
    }

    @Test
    void getSalesByDateRangeFallsBackToTokenBranchWhenRequestBranchIsBlank() {
        CompanyOid companyOid = CompanyOid.of("company-1");
        when(companyService.resolveReadCompanyOid("param-company")).thenReturn(companyOid);
        when(companyContextProvider.currentBranchOid()).thenReturn(Optional.of("token-branch"));
        when(saleRepository.findBySaleDateBetween(eq(companyOid), any(), any(), eq(SaleBranchFilter.byBranch("token-branch"))))
                .thenReturn(List.of());

        saleService.getSalesByDateRange(
                "param-company", LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30), "   ");

        verify(saleRepository).findBySaleDateBetween(
                eq(companyOid),
                eq(LocalDateTime.of(2026, 9, 1, 0, 0, 0)),
                eq(LocalDateTime.of(2026, 9, 30, 23, 59, 59)),
                eq(SaleBranchFilter.byBranch("token-branch"))
        );
    }

    @Test
    void getSalesByDateRangeAppliesNoBranchFilterWhenRequestAndTokenHaveNoBranch() {
        CompanyOid companyOid = CompanyOid.of("company-1");
        when(companyService.resolveReadCompanyOid("param-company")).thenReturn(companyOid);
        when(companyContextProvider.currentBranchOid()).thenReturn(Optional.empty());
        when(saleRepository.findBySaleDateBetween(eq(companyOid), any(), any(), eq(SaleBranchFilter.all())))
                .thenReturn(List.of());

        saleService.getSalesByDateRange(
                "param-company", LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30), null);

        verify(saleRepository).findBySaleDateBetween(
                eq(companyOid),
                eq(LocalDateTime.of(2026, 9, 1, 0, 0, 0)),
                eq(LocalDateTime.of(2026, 9, 30, 23, 59, 59)),
                eq(SaleBranchFilter.all())
        );
    }

    @Test
    void getSalesHistoryPageFallsBackToTokenBranchAndSeparatesCachePerBranch() {
        CompanyOid companyOid = CompanyOid.of("company-1");
        when(companyService.resolveReadCompanyOid(any())).thenReturn(companyOid);
        when(companyContextProvider.currentBranchOid()).thenReturn(Optional.of("token-branch"));
        when(saleRepository.findCursorPageBySaleDateBetween(
                eq(companyOid), any(), any(), any(), any(), any(), anyBoolean(),
                any(), any(), any(), anyInt(), anyBoolean()))
                .thenReturn(List.of());

        saleService.getSalesHistoryPage(
                null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                null, null, "date", "desc", null, "next", 10);
        saleService.getSalesHistoryPage(
                null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                "token-branch", null, "date", "desc", null, "next", 10);
        saleService.getSalesHistoryPage(
                null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                "other-branch", null, "date", "desc", null, "next", 10);

        verify(saleRepository, times(1)).findCursorPageBySaleDateBetween(
                eq(companyOid), any(), any(), eq(SaleBranchFilter.byBranch("token-branch")), eq(""), eq("date"), eq(false),
                isNull(), isNull(), isNull(), eq(11), eq(true));
        verify(saleRepository, times(1)).findCursorPageBySaleDateBetween(
                eq(companyOid), any(), any(), eq(SaleBranchFilter.byBranch("other-branch")), eq(""), eq("date"), eq(false),
                isNull(), isNull(), isNull(), eq(11), eq(true));
    }

    @Test
    void getHistorySummarySeparatesCachePerBranchAndKeepsExpensesCompanyWide() {
        CompanyOid companyOid = CompanyOid.of("company-1");
        when(companyService.resolveReadCompanyOid(any())).thenReturn(companyOid);
        when(saleRepository.findBySaleDateBetween(eq(companyOid), any(), any(), eq(SaleBranchFilter.byBranch("branch-1"))))
                .thenReturn(List.of(saleWithTotals(8.0, 20.0)));
        when(saleRepository.findBySaleDateBetween(eq(companyOid), any(), any(), eq(SaleBranchFilter.byBranch("branch-2"))))
                .thenReturn(List.of());
        when(expenseRepository.findActiveAndNotDeletedByCompanyAndDateRange(eq(companyOid), any(), any()))
                .thenReturn(List.of(expense(5.0)));

        SaleHistorySummaryResponse branchOneFirst = saleService.getHistorySummary(
                null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30), "branch-1");
        SaleHistorySummaryResponse branchOneSecond = saleService.getHistorySummary(
                null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30), "branch-1");
        SaleHistorySummaryResponse branchTwo = saleService.getHistorySummary(
                null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30), "branch-2");

        assertEquals(20.0, branchOneFirst.getTotalRevenue());
        assertEquals(20.0, branchOneSecond.getTotalRevenue());
        assertEquals(5.0, branchOneSecond.getTotalExpenses());
        assertEquals(0.0, branchTwo.getTotalRevenue());
        assertEquals(5.0, branchTwo.getTotalExpenses());

        verify(saleRepository, times(1)).findBySaleDateBetween(eq(companyOid), any(), any(), eq(SaleBranchFilter.byBranch("branch-1")));
        verify(saleRepository, times(1)).findBySaleDateBetween(eq(companyOid), any(), any(), eq(SaleBranchFilter.byBranch("branch-2")));
        verify(expenseRepository, times(2))
                .findActiveAndNotDeletedByCompanyAndDateRange(eq(companyOid), any(), any());
    }

    @Test
    void getTodaySalesWithAllBranchesIgnoresRequestAndTokenBranch() {
        CompanyOid companyOid = CompanyOid.of("company-1");
        when(companyService.resolveReadCompanyOid("param-company")).thenReturn(companyOid);
        when(saleRepository.findBySaleDate(eq(companyOid), any(), eq(SaleBranchFilter.all())))
                .thenReturn(List.of());

        saleService.getTodaySales("param-company", "branch-req", true, false);

        verify(companyContextProvider, never()).currentBranchOid();
        verify(saleRepository).findBySaleDate(eq(companyOid), eq(LocalDate.now()), eq(SaleBranchFilter.all()));
    }

    @Test
    void getTodaySalesWithWithoutBranchIgnoresRequestAndTokenBranch() {
        CompanyOid companyOid = CompanyOid.of("company-1");
        when(companyService.resolveReadCompanyOid("param-company")).thenReturn(companyOid);
        when(saleRepository.findBySaleDate(eq(companyOid), any(), eq(SaleBranchFilter.withoutBranch())))
                .thenReturn(List.of());

        saleService.getTodaySales("param-company", "branch-req", false, true);

        verify(companyContextProvider, never()).currentBranchOid();
        verify(saleRepository).findBySaleDate(eq(companyOid), eq(LocalDate.now()), eq(SaleBranchFilter.withoutBranch()));
    }

    @Test
    void getTodaySalesAllBranchesWinsWhenBothFlagsAreTrue() {
        CompanyOid companyOid = CompanyOid.of("company-1");
        when(companyService.resolveReadCompanyOid("param-company")).thenReturn(companyOid);
        when(saleRepository.findBySaleDate(eq(companyOid), any(), eq(SaleBranchFilter.all())))
                .thenReturn(List.of());

        saleService.getTodaySales("param-company", "branch-req", true, true);

        verify(saleRepository).findBySaleDate(eq(companyOid), eq(LocalDate.now()), eq(SaleBranchFilter.all()));
    }

    @Test
    void getSalesByDateRangeAppliesAllBranchesAndWithoutBranchFlags() {
        CompanyOid companyOid = CompanyOid.of("company-1");
        when(companyService.resolveReadCompanyOid("param-company")).thenReturn(companyOid);
        when(saleRepository.findBySaleDateBetween(eq(companyOid), any(), any(), any())).thenReturn(List.of());

        saleService.getSalesByDateRange(
                "param-company", LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30), "branch-req", true, false);
        saleService.getSalesByDateRange(
                "param-company", LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30), "branch-req", false, true);

        verify(saleRepository).findBySaleDateBetween(
                eq(companyOid), any(), any(), eq(SaleBranchFilter.all()));
        verify(saleRepository).findBySaleDateBetween(
                eq(companyOid), any(), any(), eq(SaleBranchFilter.withoutBranch()));
    }

    @Test
    void getSalesHistoryPageAppliesScopeFlagsAndSeparatesCachePerScope() {
        CompanyOid companyOid = CompanyOid.of("company-1");
        when(companyService.resolveReadCompanyOid(any())).thenReturn(companyOid);
        when(saleRepository.findCursorPageBySaleDateBetween(
                eq(companyOid), any(), any(), any(), any(), any(), anyBoolean(),
                any(), any(), any(), anyInt(), anyBoolean()))
                .thenReturn(List.of());
        when(saleMapper.toResponseListWithDetails(any(), any(), any(), any())).thenReturn(List.of());

        saleService.getSalesHistoryPage(
                null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                null, null, "date", "desc", null, "next", 10, true, false);
        saleService.getSalesHistoryPage(
                null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                null, null, "date", "desc", null, "next", 10, true, false);
        saleService.getSalesHistoryPage(
                null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                null, null, "date", "desc", null, "next", 10, false, true);
        saleService.getSalesHistoryPage(
                null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                null, null, "date", "desc", null, "next", 10, false, true);
        saleService.getSalesHistoryPage(
                null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                "branch-1", null, "date", "desc", null, "next", 10, false, false);

        verify(saleRepository, times(1)).findCursorPageBySaleDateBetween(
                eq(companyOid), any(), any(), eq(SaleBranchFilter.all()), any(), any(), anyBoolean(),
                any(), any(), any(), anyInt(), anyBoolean());
        verify(saleRepository, times(1)).findCursorPageBySaleDateBetween(
                eq(companyOid), any(), any(), eq(SaleBranchFilter.withoutBranch()), any(), any(), anyBoolean(),
                any(), any(), any(), anyInt(), anyBoolean());
        verify(saleRepository, times(1)).findCursorPageBySaleDateBetween(
                eq(companyOid), any(), any(), eq(SaleBranchFilter.byBranch("branch-1")), any(), any(), anyBoolean(),
                any(), any(), any(), anyInt(), anyBoolean());
    }

    @Test
    void getHistorySummaryWithoutBranchKeepsExpensesCompanyWideAndSeparatesCache() {
        CompanyOid companyOid = CompanyOid.of("company-1");
        when(companyService.resolveReadCompanyOid(any())).thenReturn(companyOid);
        when(saleRepository.findBySaleDateBetween(
                eq(companyOid), any(), any(), eq(SaleBranchFilter.withoutBranch())))
                .thenReturn(List.of(saleWithTotals(8.0, 20.0)));
        when(expenseRepository.findActiveAndNotDeletedByCompanyAndDateRange(eq(companyOid), any(), any()))
                .thenReturn(List.of(expense(5.0)));

        SaleHistorySummaryResponse legacyFirst = saleService.getHistorySummary(
                null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30), "branch-req", false, true);
        SaleHistorySummaryResponse legacySecond = saleService.getHistorySummary(
                null, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30), null, false, true);

        assertEquals(20.0, legacyFirst.getTotalRevenue());
        assertEquals(20.0, legacySecond.getTotalRevenue());
        assertEquals(5.0, legacySecond.getTotalExpenses());

        verify(saleRepository, times(1)).findBySaleDateBetween(
                eq(companyOid), any(), any(), eq(SaleBranchFilter.withoutBranch()));
        verify(expenseRepository, times(1))
                .findActiveAndNotDeletedByCompanyAndDateRange(eq(companyOid), any(), any());
    }

    @Test
    void createSalePersistsRequestedBranchOidWhenSessionHasNoBranch() {
        stubAuthenticatedContext();
        stubCompany(CompanyOid.of("company-1"));
        when(productRepository.findByIdAndCompany(CompanyOid.of("company-1"), "product-1"))
                .thenReturn(Optional.of(productWithBranch(5, 4)));
        stubValidUnit();
        when(saleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(saleMapper.toResponse(any())).thenAnswer(invocation -> {
            Sale saved = invocation.getArgument(0);
            SaleResponse response = new SaleResponse();
            response.setBranchOid(saved.getBranchOid());
            return response;
        });

        CreateSaleRequest request = saleRequest(40.0);
        request.setBranchOid("  branch-1  ");

        SaleResponse response = saleService.createSale(request);

        ArgumentCaptor<Sale> saleCaptor = ArgumentCaptor.forClass(Sale.class);
        verify(saleRepository).save(saleCaptor.capture());
        assertEquals("branch-1", saleCaptor.getValue().getBranchOid());
        assertEquals("branch-1", response.getBranchOid());
    }

    @Test
    void createSalePersistsTokenBranchOidOnTheSavedSale() {
        stubAuthenticatedContext();
        stubCompany(CompanyOid.of("company-1"));
        when(companyContextProvider.currentBranchOid()).thenReturn(Optional.of("branch-1"));
        when(productRepository.findByIdAndCompany(CompanyOid.of("company-1"), "product-1"))
                .thenReturn(Optional.of(productWithBranch(5, 4)));
        stubValidUnit();
        when(saleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(saleMapper.toResponse(any())).thenReturn(new SaleResponse());

        CreateSaleRequest request = saleRequest(40.0);
        request.setBranchOid("branch-1");

        saleService.createSale(request);

        ArgumentCaptor<Sale> saleCaptor = ArgumentCaptor.forClass(Sale.class);
        verify(saleRepository).save(saleCaptor.capture());
        assertEquals("branch-1", saleCaptor.getValue().getBranchOid());
    }

    @Test
    void createSalePersistsNullBranchWhenNeitherRequestNorTokenHaveBranch() {
        stubAuthenticatedContext();
        stubCompany(CompanyOid.of("company-1"));
        when(productRepository.findByIdAndCompany(CompanyOid.of("company-1"), "product-1"))
                .thenReturn(Optional.of(productWithStock(5)));
        stubValidUnit();
        when(saleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(saleMapper.toResponse(any())).thenReturn(new SaleResponse());

        saleService.createSale(saleRequest(40.0));

        ArgumentCaptor<Sale> saleCaptor = ArgumentCaptor.forClass(Sale.class);
        verify(saleRepository).save(saleCaptor.capture());
        assertNull(saleCaptor.getValue().getBranchOid());
    }
}
