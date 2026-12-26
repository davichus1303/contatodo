package com.contatodo.application.services;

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
import com.contatodo.domain.model.ProductBranch;
import com.contatodo.domain.repositories.BranchRepository;
import com.contatodo.domain.repositories.ProductRepository;
import com.contatodo.domain.repositories.ProductTransferRepository;
import com.contatodo.shared.constants.ProductTransferConstants;
import com.contatodo.shared.exceptions.InvalidRequestException;
import com.contatodo.shared.exceptions.ResourceNotFoundException;
import com.contatodo.shared.utils.DateUtils;
import com.contatodo.shared.validators.FieldValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link ProductTransferService}.
 */
@ExtendWith(MockitoExtension.class)
class ProductTransferServiceTest {

    private static final CompanyOid COMPANY_OID = CompanyOid.of("company-1");
    private static final String USER_OID = "user-1";

    @Mock
    private ProductTransferRepository productTransferRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private BranchRepository branchRepository;

    @Mock
    private ProductService productService;

    @Mock
    private UnitOfMeasureValidator unitOfMeasureValidator;

    @Mock
    private AuthenticatedUserProvider authenticatedUserProvider;

    @Mock
    private CompanyService companyService;

    @Mock
    private ModulePermissionChecker modulePermissionChecker;

    private ProductTransferService productTransferService;
    private final Map<String, Product> catalogProducts = new HashMap<>();
    private final Map<String, UnitOfMeasure> catalogUnits = new HashMap<>();
    private boolean productsStubbed;
    private boolean unitsStubbed;

    @BeforeEach
    void setUp() {
        productTransferService = new ProductTransferService(
                productTransferRepository,
                productRepository,
                branchRepository,
                productService,
                unitOfMeasureValidator,
                new PackConversionService(),
                new ProductTransferMapper(),
                new ProductTransferValidator(new FieldValidator()),
                authenticatedUserProvider,
                companyService,
                modulePermissionChecker
        );
    }

    @Test
    void createTransferResolvesLinesMovesStockAndSavesTheTransfer() {
        CreateProductTransferRequest request = createRequest(itemRequest("product-1", 4));
        stubCatalog("product-1");
        stubUnit("unit-1", "Unidad", false);
        stubBranches();
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(COMPANY_OID);
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn(USER_OID);
        when(productTransferRepository.save(any(ProductTransfer.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProductTransferResponse response = productTransferService.createTransfer(request);

        ArgumentCaptor<List<BranchStockTransfer>> captor = ArgumentCaptor.forClass(List.class);
        verify(productService).transferBranchStock(eq(COMPANY_OID), captor.capture());
        BranchStockTransfer movement = captor.getValue().get(0);
        assertEquals("product-1", movement.productOid());
        assertEquals("branch-1", movement.originBranchOid());
        assertEquals("branch-2", movement.destinationBranchOid());
        assertEquals(4, movement.quantity());

        assertEquals("product-1", response.getProducts().get(0).getProductOid());
        assertEquals("Cafe", response.getProducts().get(0).getProductName());
        assertEquals("Unidad", response.getProducts().get(0).getUnitName());
        assertEquals("Centro", response.getProducts().get(0).getOriginBranchName());
        assertEquals("Norte", response.getProducts().get(0).getDestinationBranchName());
        assertEquals(USER_OID, response.getByUserOid());
        assertEquals("company-1", response.getCompanyOid());
        assertFalse(response.getIsDeleted());
    }

    @Test
    void createTransferRejectsAnUnknownProductBeforeMovingStock() {
        CreateProductTransferRequest request = createRequest(itemRequest("missing", 1));
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(COMPANY_OID);
        when(productRepository.findByIds(eq(COMPANY_OID), any())).thenReturn(List.of());

        assertThrows(ResourceNotFoundException.class, () -> productTransferService.createTransfer(request));
        verify(productService, never()).transferBranchStock(any(), anyList());
        verify(productTransferRepository, never()).save(any());
    }

    @Test
    void createTransferRejectsDuplicatedRoutes() {
        ProductTransferItemRequest first = itemRequest("product-1", 1);
        ProductTransferItemRequest second = itemRequest("product-1", 2);
        CreateProductTransferRequest request = createRequest(first, second);

        assertThrows(InvalidRequestException.class, () -> productTransferService.createTransfer(request));
        verify(productService, never()).transferBranchStock(any(), anyList());
    }

    @Test
    void createTransferRejectsSameOriginAndDestination() {
        ProductTransferItemRequest item = itemRequest("product-1", 1);
        item.setDestinationBranchOid("branch-1");
        CreateProductTransferRequest request = createRequest(item);

        assertThrows(InvalidRequestException.class, () -> productTransferService.createTransfer(request));
    }

    @Test
    void createTransferConvertsPackQuantitiesToBaseUnits() {
        ProductTransferItemRequest item = itemRequest("product-1", 2);
        item.setUnitOfMeasureOid("unit-pack");
        CreateProductTransferRequest request = createRequest(item);
        stubCatalog("product-1");
        stubUnit("unit-pack", "Caja", true);
        stubBranches();
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(COMPANY_OID);
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn(USER_OID);
        when(productTransferRepository.save(any(ProductTransfer.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProductTransferResponse response = productTransferService.createTransfer(request);

        assertEquals(6, response.getProducts().get(0).getQuantity());
    }

    @Test
    void updateTransferRevertsOnlyChangedLinesAndAppliesTheNewOnes() {
        ProductTransfer existing = storedTransfer(
                item("product-1", 4, "unit-1"),
                item("product-2", 2, "unit-1")
        );
        UpdateProductTransferRequest request = new UpdateProductTransferRequest();
        request.setProducts(List.of(
                itemRequest("product-1", 4),
                itemRequest("product-2", 5),
                itemRequest("product-3", 1)
        ));
        stubCatalog("product-1");
        stubCatalog("product-2");
        stubCatalog("product-3");
        stubUnit("unit-1", "Unidad", false);
        stubBranches();
        when(companyService.resolveRequiredCompanyOid(null)).thenReturn(COMPANY_OID);
        when(productTransferRepository.findNotDeletedByIdAndCompany(COMPANY_OID, "transfer-1"))
                .thenReturn(Optional.of(existing));
        when(productTransferRepository.save(any(ProductTransfer.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        productTransferService.updateTransfer("transfer-1", null, request);

        ArgumentCaptor<List<BranchStockTransfer>> revertCaptor = ArgumentCaptor.forClass(List.class);
        verify(productService).revertBranchStock(eq(COMPANY_OID), revertCaptor.capture());
        assertEquals(1, revertCaptor.getValue().size());
        assertEquals("product-2", revertCaptor.getValue().get(0).productOid());
        assertEquals(2, revertCaptor.getValue().get(0).quantity());

        ArgumentCaptor<List<BranchStockTransfer>> applyCaptor = ArgumentCaptor.forClass(List.class);
        verify(productService).transferBranchStock(eq(COMPANY_OID), applyCaptor.capture());
        assertEquals(2, applyCaptor.getValue().size());
        assertEquals("product-2", applyCaptor.getValue().get(0).productOid());
        assertEquals(5, applyCaptor.getValue().get(0).quantity());
        assertEquals("product-3", applyCaptor.getValue().get(1).productOid());
    }

    @Test
    void updateTransferKeepsTheCreatorAndRefreshesTheLines() {
        ProductTransfer existing = storedTransfer(item("product-1", 4, "unit-1"));
        UpdateProductTransferRequest request = new UpdateProductTransferRequest();
        request.setProducts(List.of(itemRequest("product-1", 4)));
        stubCatalog("product-1");
        stubUnit("unit-1", "Unidad", false);
        stubBranches();
        when(companyService.resolveRequiredCompanyOid(null)).thenReturn(COMPANY_OID);
        when(productTransferRepository.findNotDeletedByIdAndCompany(COMPANY_OID, "transfer-1"))
                .thenReturn(Optional.of(existing));
        when(productTransferRepository.save(any(ProductTransfer.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProductTransferResponse response = productTransferService.updateTransfer("transfer-1", null, request);

        assertEquals(USER_OID, response.getByUserOid());
        assertEquals(1, response.getProducts().size());
        verify(productService, never()).revertBranchStock(any(), anyList());
        verify(productService, never()).transferBranchStock(any(), anyList());
    }

    @Test
    void deleteTransferRevertsEveryLineAndMarksTheTransferAsDeleted() {
        ProductTransfer existing = storedTransfer(item("product-1", 4, "unit-1"));
        when(companyService.resolveRequiredCompanyOid(null)).thenReturn(COMPANY_OID);
        when(productTransferRepository.findNotDeletedByIdAndCompany(COMPANY_OID, "transfer-1"))
                .thenReturn(Optional.of(existing));
        when(productTransferRepository.save(any(ProductTransfer.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        productTransferService.deleteTransfer("transfer-1", null);

        ArgumentCaptor<List<BranchStockTransfer>> captor = ArgumentCaptor.forClass(List.class);
        verify(productService).revertBranchStock(eq(COMPANY_OID), captor.capture());
        assertEquals(1, captor.getValue().size());
        assertEquals("product-1", captor.getValue().get(0).productOid());

        ArgumentCaptor<ProductTransfer> transferCaptor = ArgumentCaptor.forClass(ProductTransfer.class);
        verify(productTransferRepository).save(transferCaptor.capture());
        assertTrue(transferCaptor.getValue().getIsDeleted());
    }

    @Test
    void deleteTransferRejectsAMissingTransfer() {
        when(companyService.resolveRequiredCompanyOid(null)).thenReturn(COMPANY_OID);
        when(productTransferRepository.findNotDeletedByIdAndCompany(COMPANY_OID, "missing"))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> productTransferService.deleteTransfer("missing", null));
        verify(productService, never()).revertBranchStock(any(), anyList());
    }

    @Test
    void getTransfersPageReturnsTheCursorPage() {
        ProductTransfer transfer = storedTransfer(item("product-1", 4, "unit-1"));
        LocalDate selectedDate = LocalDate.now().minusDays(1);
        when(companyService.resolveReadCompanyOid("company-1")).thenReturn(COMPANY_OID);
        when(productTransferRepository.findCursorPageNotDeleted(
                eq(COMPANY_OID),
                eq(selectedDate.atTime(0, 1)),
                eq(DateUtils.endOfDay(selectedDate)),
                eq(false), any(), any(), eq(11), eq(true)))
                .thenReturn(List.of(transfer));

        CursorPageResponse<ProductTransferResponse> page = productTransferService.getTransfersPage(
                selectedDate, selectedDate,
                "company-1", "date", "desc", null, "next", 10);

        assertEquals(1, page.getContent().size());
        assertEquals("product-1", page.getContent().get(0).getProducts().get(0).getProductOid());
        assertFalse(page.isHasNext());
    }

    @Test
    void getTransferByIdReturnsTheStoredTransfer() {
        ProductTransfer transfer = storedTransfer(item("product-1", 4, "unit-1"));
        when(companyService.resolveReadCompanyOid(null)).thenReturn(COMPANY_OID);
        when(productTransferRepository.findNotDeletedByIdAndCompany(COMPANY_OID, "transfer-1"))
                .thenReturn(Optional.of(transfer));

        ProductTransferResponse response = productTransferService.getTransferById("transfer-1", null);

        assertEquals("transfer-1", response.getId());
    }

    private CreateProductTransferRequest createRequest(ProductTransferItemRequest... items) {
        CreateProductTransferRequest request = new CreateProductTransferRequest();
        request.setCompanyOid("company-1");
        request.setProducts(List.of(items));
        return request;
    }

    private ProductTransferItemRequest itemRequest(String productOid, int quantity) {
        ProductTransferItemRequest item = new ProductTransferItemRequest();
        item.setProductOid(productOid);
        item.setQuantity(quantity);
        item.setUnitOfMeasureOid("unit-1");
        item.setOriginBranchOid("branch-1");
        item.setDestinationBranchOid("branch-2");
        return item;
    }

    private void stubCatalog(String productOid) {
        catalogProducts.put(productOid, Product.builder()
                .id(productOid)
                .name("Cafe")
                .stock(10)
                .realCost(10.0)
                .unitRealCost(10.0)
                .unitPublicCost(15.0)
                .packSize(3)
                .branches(List.of(
                        new ProductBranch("branch-1", "Centro", 6),
                        new ProductBranch("branch-2", "Norte", 4)
                ))
                .build());
        if (!productsStubbed) {
            productsStubbed = true;
            when(productRepository.findByIds(eq(COMPANY_OID), any()))
                    .thenAnswer(invocation -> {
                        Collection<String> ids = invocation.getArgument(1);
                        return catalogProducts.values().stream()
                                .filter(product -> ids.contains(product.getId()))
                                .toList();
                    });
        }
    }

    private void stubUnit(String unitOid, String name, boolean isPack) {
        catalogUnits.put(unitOid, unit(unitOid, name, isPack));
        if (!unitsStubbed) {
            unitsStubbed = true;
            when(unitOfMeasureValidator.resolveActiveByCompany(COMPANY_OID))
                    .thenAnswer(invocation -> new HashMap<>(catalogUnits));
        }
    }

    private void stubBranches() {
        when(branchRepository.findActiveByCompany(COMPANY_OID))
                .thenReturn(List.of(
                        branch("branch-1", "Centro"),
                        branch("branch-2", "Norte")
                ));
    }

    private UnitOfMeasure unit(String id, String name, boolean isPack) {
        return UnitOfMeasure.builder()
                .id(id)
                .name(name)
                .abrev(name)
                .isActive(true)
                .isPack(isPack)
                .build();
    }

    private Branch branch(String id, String name) {
        return Branch.builder()
                .id(id)
                .name(name)
                .companyOid("company-1")
                .isActive(true)
                .isDelete(false)
                .build();
    }

    private ProductTransferItem item(String productOid, int quantity, String unitOid) {
        return ProductTransferItem.builder()
                .productOid(productOid)
                .productName("Cafe")
                .quantity(quantity)
                .unitOfMeasureOid(unitOid)
                .unitName("Unidad")
                .originBranchOid("branch-1")
                .originBranchName("Centro")
                .destinationBranchOid("branch-2")
                .destinationBranchName("Norte")
                .build();
    }

    private ProductTransfer storedTransfer(ProductTransferItem... items) {
        LocalDateTime now = LocalDateTime.now();
        return ProductTransfer.builder()
                .id("transfer-1")
                .products(List.of(items))
                .byUserOid(USER_OID)
                .companyOid(COMPANY_OID)
                .createdDate(now)
                .updatedDate(now)
                .isDeleted(false)
                .build();
    }
}
