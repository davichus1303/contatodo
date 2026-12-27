package com.contatodo.application.services;

import com.contatodo.application.cache.ReadThroughCache;
import com.contatodo.application.dto.BranchStockTransfer;
import com.contatodo.application.dto.ProductBranchDto;
import com.contatodo.application.dto.request.CreateProductRequest;
import com.contatodo.application.dto.request.UpdateProductRequest;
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
import com.contatodo.domain.model.PageResult;
import com.contatodo.domain.model.ProductBranch;
import com.contatodo.domain.repositories.BranchRepository;
import com.contatodo.domain.repositories.ProductRepository;
import com.contatodo.domain.repositories.UnitOfMeasureRepository;
import com.contatodo.domain.repositories.UserRepository;
import com.contatodo.shared.constants.AuthConstants;
import com.contatodo.shared.constants.ProductConstants;
import com.contatodo.shared.exceptions.InvalidRequestException;
import com.contatodo.shared.exceptions.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link ProductService} covering creation and lookup rules.
 */
@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private UnitOfMeasureRepository unitOfMeasureRepository;

    @Mock
    private BranchRepository branchRepository;

    private UnitOfMeasureValidator unitOfMeasureValidator;

    @Mock
    private ProductValidator productValidator;

    @Mock
    private ProductMapper productMapper;

    @Mock
    private AuthenticatedUserProvider authenticatedUserProvider;

    @Mock
    private CompanyContextProvider companyContextProvider;

    @Mock
    private CompanyService companyService;

    @Mock
    private ModulePermissionChecker modulePermissionChecker;

    private ProductService productService;

    @BeforeEach
    void setUp() {
        unitOfMeasureValidator = new UnitOfMeasureValidator(unitOfMeasureRepository);
        productService = new ProductService(
                productRepository, userRepository, unitOfMeasureRepository, branchRepository, unitOfMeasureValidator,
                productValidator, productMapper, authenticatedUserProvider, companyContextProvider, companyService,
                new ReadThroughCache(new ConcurrentMapCacheManager()), modulePermissionChecker
        );
    }

    private User owner() {
        return User.builder()
                .id("user-1")
                .userName("david")
                .email("david@example.com")
                .password("hashed")
                .name("David")
                .build();
    }

    private UnitOfMeasure unitOfMeasure(String id, String name) {
        return UnitOfMeasure.builder()
                .id(id)
                .name(name)
                .abrev(name.substring(0, 1))
                .companyOid("company-1")
                .isActive(true)
                .isDeleted(false)
                .build();
    }

    private CreateProductRequest createRequest() {
        CreateProductRequest request = new CreateProductRequest();
        request.setName("Cafe");
        request.setStock(10);
        return request;
    }

    @Test
    void createProductUsesTheRequestedCompanyWhenTheTokenHasNone() {
        CreateProductRequest request = createRequest();
        request.setCompanyOid("company-9");
        when(authenticatedUserProvider.getCurrentUserEmail()).thenReturn("david@example.com");
        when(userRepository.findByEmail("david@example.com")).thenReturn(Optional.of(owner()));
        when(companyService.resolveCompanyOid("company-9")).thenReturn(CompanyOid.of("company-9"));
        when(productRepository.findTopByOrderByCodeDesc()).thenReturn(Optional.empty());
        when(productRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(productMapper.toResponse(any())).thenReturn(new com.contatodo.application.dto.response.ProductResponse());

        productService.createProduct(request);

        verify(productMapper).toEntity(any(), eq("1"), eq("user-1"), eq(CompanyOid.of("company-9")), eq(List.of()));
    }

    @Test
    void createProductRejectsARequestedCompanyThatDoesNotExist() {
        CreateProductRequest request = createRequest();
        request.setCompanyOid("company-404");
        when(authenticatedUserProvider.getCurrentUserEmail()).thenReturn("david@example.com");
        when(userRepository.findByEmail("david@example.com")).thenReturn(Optional.of(owner()));
        when(companyService.resolveCompanyOid("company-404")).thenThrow(
                new ResourceNotFoundException("Company is not available. Id: company-404")
        );

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> productService.createProduct(request)
        );

        assertTrue(exception.getMessage().contains("company-404"));
        verify(productRepository, never()).save(any());
    }

    @Test
    void createProductIgnoresTheRequestedCompanyWhenTheTokenHasOne() {
        CreateProductRequest request = createRequest();
        request.setCompanyOid("company-9");
        when(authenticatedUserProvider.getCurrentUserEmail()).thenReturn("david@example.com");
        when(userRepository.findByEmail("david@example.com")).thenReturn(Optional.of(owner()));
        when(companyService.resolveCompanyOid("company-9")).thenReturn(CompanyOid.of("company-1"));
        when(productRepository.findTopByOrderByCodeDesc()).thenReturn(Optional.empty());
        when(productRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(productMapper.toResponse(any())).thenReturn(new com.contatodo.application.dto.response.ProductResponse());

        productService.createProduct(request);

        verify(productMapper).toEntity(any(), eq("1"), eq("user-1"), eq(CompanyOid.of("company-1")), eq(List.of()));
    }

    @Test
    void createProductIgnoresABlankRequestedCompany() {
        CreateProductRequest request = createRequest();
        request.setCompanyOid("   ");
        when(authenticatedUserProvider.getCurrentUserEmail()).thenReturn("david@example.com");
        when(userRepository.findByEmail("david@example.com")).thenReturn(Optional.of(owner()));
        when(companyService.resolveCompanyOid("   ")).thenReturn(null);
        when(productRepository.findTopByOrderByCodeDesc()).thenReturn(Optional.empty());
        when(productRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(productMapper.toResponse(any())).thenReturn(new com.contatodo.application.dto.response.ProductResponse());

        productService.createProduct(request);

        verify(productMapper).toEntity(any(), eq("1"), eq("user-1"), isNull(), eq(List.of()));
    }

    @Test
    void createProductRejectsUnknownAuthenticatedUser() {
        when(authenticatedUserProvider.getCurrentUserEmail()).thenReturn("ghost@example.com");
        when(userRepository.findByEmail("ghost@example.com")).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> productService.createProduct(createRequest())
        );
        assertEquals(ProductConstants.USER_NOT_FOUND, exception.getMessage());
        verify(productRepository, never()).save(any());
    }

    @Test
    void createProductAssignsCompanyToNormalUser() {
        when(authenticatedUserProvider.getCurrentUserEmail()).thenReturn("david@example.com");
        when(userRepository.findByEmail("david@example.com")).thenReturn(Optional.of(owner()));
        when(companyService.resolveCompanyOid(nullable(String.class))).thenReturn(CompanyOid.of("company-1"));
        when(productRepository.findTopByOrderByCodeDesc()).thenReturn(Optional.empty());
        when(productRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(productMapper.toResponse(any())).thenReturn(new com.contatodo.application.dto.response.ProductResponse());

        productService.createProduct(createRequest());

        verify(productMapper).toEntity(any(), eq("1"), eq("user-1"), eq(CompanyOid.of("company-1")), eq(List.of()));
    }

    @Test
    void createProductAssignsNullCompanyWhenTheTokenCarriesNoCompany() {
        when(authenticatedUserProvider.getCurrentUserEmail()).thenReturn("david@example.com");
        when(userRepository.findByEmail("david@example.com")).thenReturn(Optional.of(owner()));
        when(productRepository.findTopByOrderByCodeDesc()).thenReturn(Optional.empty());
        when(productRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(productMapper.toResponse(any())).thenReturn(new com.contatodo.application.dto.response.ProductResponse());

        productService.createProduct(createRequest());

        verify(productMapper).toEntity(any(), eq("1"), eq("user-1"), isNull(), eq(List.of()));
    }

    @Test
    void createProductAssignsNullCompanyToRoot() {
        when(authenticatedUserProvider.getCurrentUserEmail()).thenReturn("david@example.com");
        when(userRepository.findByEmail("david@example.com")).thenReturn(Optional.of(owner()));
        when(productRepository.findTopByOrderByCodeDesc()).thenReturn(Optional.empty());
        when(productRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(productMapper.toResponse(any())).thenReturn(new com.contatodo.application.dto.response.ProductResponse());

        productService.createProduct(createRequest());

        verify(productMapper).toEntity(any(), eq("1"), eq("user-1"), isNull(), eq(List.of()));
    }

    @Test
    void createProductValidatesUnitsOfMeasureBelongToTheCompany() {
        CreateProductRequest request = createRequest();
        request.setCompanyOid("company-1");
        request.setUnitOfMeasures(List.of("uom-1"));
        when(authenticatedUserProvider.getCurrentUserEmail()).thenReturn("david@example.com");
        when(userRepository.findByEmail("david@example.com")).thenReturn(Optional.of(owner()));
        when(companyService.resolveCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(productRepository.findTopByOrderByCodeDesc()).thenReturn(Optional.empty());
        when(unitOfMeasureRepository.findActiveByCompany(CompanyOid.of("company-1")))
                .thenReturn(List.of(unitOfMeasure("uom-1", "Kilogramo")));
        when(productRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(productMapper.toResponse(any())).thenReturn(new ProductResponse());

        productService.createProduct(request);

        verify(unitOfMeasureRepository).findActiveByCompany(CompanyOid.of("company-1"));
        verify(productRepository).save(any());
    }

    @Test
    void createProductRejectsUnitsOfMeasureThatDoNotExistForTheCompany() {
        CreateProductRequest request = createRequest();
        request.setCompanyOid("company-1");
        request.setUnitOfMeasures(List.of("uom-1", "uom-missing"));
        when(authenticatedUserProvider.getCurrentUserEmail()).thenReturn("david@example.com");
        when(userRepository.findByEmail("david@example.com")).thenReturn(Optional.of(owner()));
        when(companyService.resolveCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(productRepository.findTopByOrderByCodeDesc()).thenReturn(Optional.empty());
        when(unitOfMeasureRepository.findActiveByCompany(CompanyOid.of("company-1")))
                .thenReturn(List.of(unitOfMeasure("uom-1", "Kilogramo")));

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> productService.createProduct(request)
        );

        assertTrue(exception.getDetails().contains("Unit of measure not found: uom-missing"));
        verify(productRepository, never()).save(any());
    }

    @Test
    void getProductByCodeDelegatesCompanyResolutionAndQueriesWithTheResult() {
        Product product = Product.builder()
                .id("p-1")
                .name("Cafe")
                .stock(5)
                .code("42")
                .realCost(50.0)
                .unitRealCost(10.0)
                .unitPublicCost(15.0)
                .isActive(true)
                .byUserOid("user-1")
                .build();
        when(companyService.resolveReadCompanyOid("param-company")).thenReturn(CompanyOid.of("resolved-company"));
        when(productRepository.findByCode(eq(CompanyOid.of("resolved-company")), eq("42"), isNull(), eq(false)))
                .thenReturn(Optional.of(product));
        when(productMapper.toResponse(product)).thenReturn(new com.contatodo.application.dto.response.ProductResponse());

        productService.getProductByCode("param-company", null, "42", false);

        verify(companyService).resolveReadCompanyOid("param-company");
        verify(productRepository).findByCode(eq(CompanyOid.of("resolved-company")), eq("42"), isNull(), eq(false));
        verify(productRepository, never()).findByCode(eq(CompanyOid.of("param-company")), any(), any(), eq(false));
        verify(productMapper).toResponse(product);
        verify(modulePermissionChecker, never()).requirePermission(any(), any());
    }

    @Test
    void getProductByUnknownCodeThrowsNotFound() {
        when(companyService.resolveReadCompanyOid(any())).thenReturn(CompanyOid.of("claim-company"));
        when(productRepository.findByCode(eq(CompanyOid.of("claim-company")), eq("999"), isNull(), eq(false)))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> productService.getProductByCode("param-company", null, "999", false)
        );
        assertEquals(ProductConstants.PRODUCT_NOT_FOUND, exception.getMessage());
    }

    @Test
    void getAllProductsDelegatesCompanyResolutionAndQueriesWithTheResult() {
        when(companyService.resolveReadCompanyOid("param-company")).thenReturn(CompanyOid.of("resolved-company"));
        when(productRepository.findAll(eq(CompanyOid.of("resolved-company")))).thenReturn(java.util.List.of());
        when(productMapper.toResponseList(any())).thenReturn(java.util.List.of());

        productService.getAllProducts("param-company");

        verify(companyService).resolveReadCompanyOid("param-company");
        verify(productRepository).findAll(eq(CompanyOid.of("resolved-company")));
        verify(productRepository, never()).findAll(eq(CompanyOid.of("param-company")));
    }

    @Test
    void getAllProductsPropagatesAnUnresolvableCompany() {
        when(companyService.resolveReadCompanyOid(any())).thenThrow(
                new ResourceNotFoundException(AuthConstants.COMPANY_CONTEXT_REQUIRED)
        );

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> productService.getAllProducts("anything")
        );
        assertEquals(AuthConstants.COMPANY_CONTEXT_REQUIRED, exception.getMessage());
        verify(productRepository, never()).findAll(any());
    }

    @Test
    void getProductsPageDelegatesParamsAndMapsPaginationMetadata() {
        when(companyService.resolveReadCompanyOid("param-company")).thenReturn(CompanyOid.of("resolved-company"));
        when(productRepository.findPage(
                eq(CompanyOid.of("resolved-company")), eq("cafe"), eq("price"), eq(false), eq(1), eq(10)))
                .thenReturn(new PageResult<>(List.of(), 25, 1, 10));
        when(productMapper.toResponseList(any())).thenReturn(List.of());

        var page = productService.getProductsPage("param-company", "cafe", "price", "desc", 1, 10);

        assertEquals(1, page.getPage());
        assertEquals(10, page.getSize());
        assertEquals(25, page.getTotalElements());
        assertEquals(3, page.getTotalPages());
        verify(productRepository).findPage(
                eq(CompanyOid.of("resolved-company")), eq("cafe"), eq("price"), eq(false), eq(1), eq(10));
    }

    @Test
    void getProductsPageServesRepeatedIdenticalReadsFromCache() {
        CompanyOid companyOid = CompanyOid.of("company-1");
        when(companyService.resolveReadCompanyOid(any())).thenReturn(companyOid);
        when(productRepository.findPage(eq(companyOid), any(), any(), anyBoolean(), anyInt(), anyInt()))
                .thenReturn(new PageResult<>(List.of(), 0, 0, 10));
        when(productMapper.toResponseList(any())).thenReturn(List.of());

        productService.getProductsPage(null, " Cafe ", "name", "asc", 0, 10);
        productService.getProductsPage(null, "cafe", "name", "asc", 0, 10);

        verify(productRepository, times(1)).findPage(
                eq(companyOid), eq("cafe"), eq("name"), eq(true), eq(0), eq(10));
    }

    @Test
    void updateProductInvalidatesTheCachedProductsPageOfItsCompany() {
        CompanyOid companyOid = CompanyOid.of("company-1");
        Product existing = Product.builder()
                .id("p-1")
                .name("Cafe")
                .stock(5)
                .code("42")
                .companyOid(companyOid)
                .byUserOid("creator-1")
                .build();
        when(companyService.resolveReadCompanyOid(any())).thenReturn(companyOid);
        when(productRepository.findPage(eq(companyOid), any(), any(), anyBoolean(), anyInt(), anyInt()))
                .thenReturn(new PageResult<>(List.of(), 0, 0, 10));
        when(productMapper.toResponseList(any())).thenReturn(List.of());

        productService.getProductsPage(null, null, null, null, 0, 10);

        when(productRepository.findById("p-1")).thenReturn(Optional.of(existing));
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("editor-1");
        when(productMapper.applyUpdate(any(), any(), eq("editor-1"), nullable(List.class))).thenReturn(existing);
        when(productRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(productMapper.toResponse(any())).thenReturn(new com.contatodo.application.dto.response.ProductResponse());

        productService.updateProduct("p-1", new UpdateProductRequest());
        productService.getProductsPage(null, null, null, null, 0, 10);

        verify(productRepository, times(2)).findPage(
                eq(companyOid), any(), any(), anyBoolean(), anyInt(), anyInt());
    }

    @Test
    void getProductsPageDefaultsToNameAscending() {
        when(companyService.resolveReadCompanyOid(any())).thenReturn(CompanyOid.of("claim-company"));
        when(productRepository.findPage(any(), eq(""), eq("name"), eq(true), eq(0), eq(10)))
                .thenReturn(new PageResult<>(List.of(), 0, 0, 10));
        when(productMapper.toResponseList(any())).thenReturn(List.of());

        productService.getProductsPage(null, null, null, null, 0, 10);

        verify(productRepository).findPage(any(), eq(""), eq("name"), eq(true), eq(0), eq(10));
    }

    @Test
    void getProductsPageRejectsInvalidPageAndSize() {
        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> productService.getProductsPage(null, null, "name", "asc", -1, 10)
        );
        assertTrue(exception.getDetails().contains(ProductConstants.PRODUCT_PAGE_INVALID));
        verify(productRepository, never()).findPage(any(), any(), any(), anyBoolean(), anyInt(), anyInt());
    }

    @Test
    void getProductsPageRejectsOversizedPage() {
        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> productService.getProductsPage(null, null, "name", "asc", 0, ProductConstants.PRODUCT_PAGE_MAX_SIZE + 1)
        );
        assertTrue(exception.getDetails().contains(ProductConstants.PRODUCT_PAGE_INVALID));
    }

    @Test
    void getProductsPageRejectsUnknownSortField() {
        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> productService.getProductsPage(null, null, "weight", "asc", 0, 10)
        );
        assertTrue(exception.getDetails().contains(ProductConstants.PRODUCT_SORT_INVALID));
        verify(productRepository, never()).findPage(any(), any(), any(), anyBoolean(), anyInt(), anyInt());
    }

    @Test
    void getProductsPageRejectsUnknownSortDirection() {
        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> productService.getProductsPage(null, null, "name", "sideways", 0, 10)
        );
        assertTrue(exception.getDetails().contains(ProductConstants.PRODUCT_SORT_INVALID));
    }

    @Test
    void getProductByCodeForwardsOnlyWithStockToTheRepository() {
        when(companyService.resolveReadCompanyOid("param-company")).thenReturn(CompanyOid.of("resolved-company"));
        when(productRepository.findByCode(eq(CompanyOid.of("resolved-company")), eq("42"), isNull(), eq(true)))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> productService.getProductByCode("param-company", null, "42", true)
        );

        verify(productRepository).findByCode(
                eq(CompanyOid.of("resolved-company")), eq("42"), isNull(), eq(true));
    }

    @Test
    void getProductsByNameDelegatesCompanyResolutionAndQueriesWithTheResult() {
        when(companyService.resolveReadCompanyOid("param-company")).thenReturn(CompanyOid.of("param-company"));
        when(productRepository.findByName(eq(CompanyOid.of("param-company")), eq("Cafe"), isNull(), isNull(), eq(false)))
                .thenReturn(java.util.List.of());
        when(productMapper.toResponseList(any())).thenReturn(java.util.List.of());

        productService.getProductsByName("param-company", null, "Cafe", null, false);

        verify(companyService).resolveReadCompanyOid("param-company");
        verify(productRepository).findByName(eq(CompanyOid.of("param-company")), eq("Cafe"), isNull(), isNull(), eq(false));
        verify(modulePermissionChecker, never()).requirePermission(any(), any());
    }

    @Test
    void getProductsByNamePassesTheLimitToTheRepository() {
        when(companyService.resolveReadCompanyOid("param-company")).thenReturn(CompanyOid.of("param-company"));
        when(productRepository.findByName(eq(CompanyOid.of("param-company")), eq("Cafe"), eq(3), isNull(), eq(false)))
                .thenReturn(java.util.List.of());
        when(productMapper.toResponseList(any())).thenReturn(java.util.List.of());

        productService.getProductsByName("param-company", null, "Cafe", 3, false);

        verify(productRepository).findByName(eq(CompanyOid.of("param-company")), eq("Cafe"), eq(3), isNull(), eq(false));
    }

    @Test
    void getProductsByNamePrefersTheRequestedBranchOverTheSessionOne() {
        when(companyService.resolveReadCompanyOid("param-company")).thenReturn(CompanyOid.of("param-company"));
        when(productRepository.findByName(eq(CompanyOid.of("param-company")), eq("Cafe"), isNull(), eq("requested-branch"), eq(false)))
                .thenReturn(java.util.List.of());
        when(productMapper.toResponseList(any())).thenReturn(java.util.List.of());

        productService.getProductsByName("param-company", "requested-branch", "Cafe", null, false);

        verify(productRepository).findByName(
                eq(CompanyOid.of("param-company")), eq("Cafe"), isNull(), eq("requested-branch"), eq(false));
        verify(companyContextProvider, never()).currentBranchOid();
    }

    @Test
    void getProductsByNameFallsBackToTheSessionBranchWhenTheRequestHasNone() {
        when(companyService.resolveReadCompanyOid("param-company")).thenReturn(CompanyOid.of("param-company"));
        when(companyContextProvider.currentBranchOid()).thenReturn(Optional.of("session-branch"));
        when(productRepository.findByName(eq(CompanyOid.of("param-company")), eq("Cafe"), isNull(), eq("session-branch"), eq(false)))
                .thenReturn(java.util.List.of());
        when(productMapper.toResponseList(any())).thenReturn(java.util.List.of());

        productService.getProductsByName("param-company", null, "Cafe", null, false);

        verify(productRepository).findByName(
                eq(CompanyOid.of("param-company")), eq("Cafe"), isNull(), eq("session-branch"), eq(false));
    }

    @Test
    void getProductsByNameAppliesNoBranchFilterWhenNeitherSourceProvidesOne() {
        when(companyService.resolveReadCompanyOid("param-company")).thenReturn(CompanyOid.of("param-company"));
        when(companyContextProvider.currentBranchOid()).thenReturn(Optional.empty());
        when(productRepository.findByName(eq(CompanyOid.of("param-company")), eq("Cafe"), isNull(), isNull(), eq(false)))
                .thenReturn(java.util.List.of());
        when(productMapper.toResponseList(any())).thenReturn(java.util.List.of());

        productService.getProductsByName("param-company", "  ", "Cafe", null, false);

        verify(productRepository).findByName(
                eq(CompanyOid.of("param-company")), eq("Cafe"), isNull(), isNull(), eq(false));
    }

    @Test
    void getProductsByNameForwardsOnlyWithStockToTheRepository() {
        when(companyService.resolveReadCompanyOid("param-company")).thenReturn(CompanyOid.of("param-company"));
        when(productRepository.findByName(
                eq(CompanyOid.of("param-company")), eq("Cafe"), eq(3), isNull(), eq(true)))
                .thenReturn(java.util.List.of());
        when(productMapper.toResponseList(any())).thenReturn(java.util.List.of());

        productService.getProductsByName("param-company", null, "Cafe", 3, true);

        verify(productRepository).findByName(
                eq(CompanyOid.of("param-company")), eq("Cafe"), eq(3), isNull(), eq(true));
    }

    @Test
    void getProductsByNameRejectsLimitsOutOfRange() {
        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> productService.getProductsByName(null, null, "Cafe", 0, false)
        );
        assertTrue(exception.getDetails().contains(ProductConstants.PRODUCT_NAME_SEARCH_LIMIT_INVALID));

        InvalidRequestException tooLarge = assertThrows(
                InvalidRequestException.class,
                () -> productService.getProductsByName(
                        null, null, "Cafe", ProductConstants.PRODUCT_NAME_SEARCH_MAX_LIMIT + 1, false)
        );
        assertTrue(tooLarge.getDetails().contains(ProductConstants.PRODUCT_NAME_SEARCH_LIMIT_INVALID));

        verify(productRepository, never()).findByName(any(), any(), any(), any(), eq(false));
    }

    @Test
    void getAvailableProductsDelegatesCompanyResolutionAndQueriesWithTheResult() {
        when(companyService.resolveReadCompanyOid("param-company")).thenReturn(CompanyOid.of("resolved-company"));
        when(productRepository.findByStockGreaterThan(eq(CompanyOid.of("resolved-company")), eq(0)))
                .thenReturn(java.util.List.of());
        when(productMapper.toResponseListWithUnitOfMeasureDetails(any(), any())).thenReturn(java.util.List.of());

        productService.getAvailableProducts("param-company");

        verify(companyService).resolveReadCompanyOid("param-company");
        verify(productRepository).findByStockGreaterThan(eq(CompanyOid.of("resolved-company")), eq(0));
    }

    @Test
    @SuppressWarnings("unchecked")
    void getAvailableProductsJoinsTheUnitsOfMeasureOfTheCompany() {
        Product product = Product.builder()
                .id("p-1")
                .name("Cafe")
                .unitOfMeasures(List.of("uom-1", "uom-missing"))
                .stock(5)
                .build();
        UnitOfMeasure kilogram = unitOfMeasure("uom-1", "Kilogramo");
        when(companyService.resolveReadCompanyOid("param-company")).thenReturn(CompanyOid.of("company-1"));
        when(productRepository.findByStockGreaterThan(CompanyOid.of("company-1"), 0)).thenReturn(List.of(product));
        when(unitOfMeasureRepository.findActiveByCompany(CompanyOid.of("company-1")))
                .thenReturn(List.of(kilogram));
        when(productMapper.toResponseListWithUnitOfMeasureDetails(any(), any())).thenReturn(List.of());

        productService.getAvailableProducts("param-company");

        ArgumentCaptor<Map<String, UnitOfMeasure>> unitsCaptor = ArgumentCaptor.forClass(Map.class);
        verify(productMapper).toResponseListWithUnitOfMeasureDetails(eq(List.of(product)), unitsCaptor.capture());
        assertEquals(Map.of("uom-1", kilogram), unitsCaptor.getValue());
    }

    @Test
    void updateProductPassesTheAuthenticatedUserAsEditor() {
        Product existing = Product.builder()
                .id("p-1")
                .name("Cafe")
                .stock(5)
                .code("42")
                .byUserOid("creator-1")
                .build();
        when(productRepository.findById("p-1")).thenReturn(Optional.of(existing));
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("editor-1");
        when(productMapper.applyUpdate(any(), any(), eq("editor-1"), nullable(List.class))).thenReturn(existing);
        when(productRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(productMapper.toResponse(any())).thenReturn(new com.contatodo.application.dto.response.ProductResponse());

        productService.updateProduct("p-1", new com.contatodo.application.dto.request.UpdateProductRequest());

        verify(productMapper).applyUpdate(eq(existing), any(), eq("editor-1"), isNull());
    }

    @Test
    void updateProductRejectsUnitsOfMeasureThatDoNotExistForTheProductCompany() {
        Product existing = Product.builder()
                .id("p-1")
                .name("Cafe")
                .stock(5)
                .code("42")
                .companyOid(CompanyOid.of("company-1"))
                .byUserOid("creator-1")
                .build();
        UpdateProductRequest request = new UpdateProductRequest();
        request.setUnitOfMeasures(List.of("uom-missing"));
        when(productRepository.findById("p-1")).thenReturn(Optional.of(existing));
        when(unitOfMeasureRepository.findActiveByCompany(CompanyOid.of("company-1")))
                .thenReturn(List.of(unitOfMeasure("uom-1", "Kilogramo")));

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> productService.updateProduct("p-1", request)
        );

        assertTrue(exception.getDetails().contains("Unit of measure not found: uom-missing"));
        verify(productRepository, never()).save(any());
    }

    @Test
    void getProductByBarcodeDelegatesCompanyResolutionAndQueriesWithTheTrimmedValue() {
        Product product = Product.builder()
                .id("p-1")
                .name("Cafe")
                .barcode("7501234567890")
                .build();
        when(companyService.resolveReadCompanyOid("param-company")).thenReturn(CompanyOid.of("resolved-company"));
        when(productRepository.findByBarcode(eq(CompanyOid.of("resolved-company")), eq("7501234567890"), isNull(), eq(false)))
                .thenReturn(Optional.of(product));
        when(productMapper.toResponse(product)).thenReturn(new ProductResponse());

        productService.getProductByBarcode("param-company", null, " 7501234567890 ", false);

        verify(companyService).resolveReadCompanyOid("param-company");
        verify(productRepository).findByBarcode(eq(CompanyOid.of("resolved-company")), eq("7501234567890"), isNull(), eq(false));
        verify(productMapper).toResponse(product);
        verify(modulePermissionChecker, never()).requirePermission(any(), any());
    }

    @Test
    void getProductByUnknownBarcodeThrowsNotFound() {
        when(companyService.resolveReadCompanyOid(any())).thenReturn(CompanyOid.of("claim-company"));
        when(productRepository.findByBarcode(eq(CompanyOid.of("claim-company")), eq("999"), isNull(), eq(false)))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> productService.getProductByBarcode("param-company", null, "999", false)
        );
        assertEquals(ProductConstants.PRODUCT_NOT_FOUND, exception.getMessage());
    }

    @Test
    void getProductByBarcodeForwardsOnlyWithStockToTheRepository() {
        when(companyService.resolveReadCompanyOid("param-company")).thenReturn(CompanyOid.of("resolved-company"));
        when(productRepository.findByBarcode(
                eq(CompanyOid.of("resolved-company")), eq("7501234567890"), isNull(), eq(true)))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> productService.getProductByBarcode("param-company", null, "7501234567890", true)
        );

        verify(productRepository).findByBarcode(
                eq(CompanyOid.of("resolved-company")), eq("7501234567890"), isNull(), eq(true));
    }

    @Test
    void getProductByBlankBarcodeThrowsNotFoundWithoutQuerying() {
        when(companyService.resolveReadCompanyOid(any())).thenReturn(CompanyOid.of("claim-company"));

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> productService.getProductByBarcode("param-company", null, "   ", false)
        );

        assertEquals(ProductConstants.PRODUCT_NOT_FOUND, exception.getMessage());
        verify(productRepository, never()).findByBarcode(any(), any(), any(), eq(false));
    }

    @Test
    void createProductChecksBarcodeUniquenessWithTheTrimmedValue() {
        CreateProductRequest request = createRequest();
        request.setBarcode(" 7501234567890 ");
        when(authenticatedUserProvider.getCurrentUserEmail()).thenReturn("david@example.com");
        when(userRepository.findByEmail("david@example.com")).thenReturn(Optional.of(owner()));
        when(companyService.resolveCompanyOid(nullable(String.class))).thenReturn(CompanyOid.of("company-1"));
        when(productRepository.findTopByOrderByCodeDesc()).thenReturn(Optional.empty());
        when(productRepository.findByBarcode(eq(CompanyOid.of("company-1")), eq("7501234567890"), isNull(), eq(false)))
                .thenReturn(Optional.empty());
        when(productRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(productMapper.toResponse(any())).thenReturn(new ProductResponse());

        productService.createProduct(request);

        verify(productRepository).findByBarcode(eq(CompanyOid.of("company-1")), eq("7501234567890"), isNull(), eq(false));
        verify(productRepository).save(any());
    }

    @Test
    void createProductRejectsABarcodeAlreadyUsedInTheCompany() {
        CreateProductRequest request = createRequest();
        request.setBarcode("7501234567890");
        when(authenticatedUserProvider.getCurrentUserEmail()).thenReturn("david@example.com");
        when(userRepository.findByEmail("david@example.com")).thenReturn(Optional.of(owner()));
        when(companyService.resolveCompanyOid(nullable(String.class))).thenReturn(CompanyOid.of("company-1"));
        when(productRepository.findTopByOrderByCodeDesc()).thenReturn(Optional.empty());
        when(productRepository.findByBarcode(eq(CompanyOid.of("company-1")), eq("7501234567890"), isNull(), eq(false)))
                .thenReturn(Optional.of(Product.builder().id("existing").name("Other").build()));

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> productService.createProduct(request)
        );

        assertTrue(exception.getDetails().contains(ProductConstants.PRODUCT_BARCODE_ALREADY_EXISTS));
        verify(productRepository, never()).save(any());
    }

    @Test
    void updateProductAllowsKeepingItsOwnBarcode() {
        Product existing = Product.builder()
                .id("p-1")
                .name("Cafe")
                .barcode("7501234567890")
                .companyOid(CompanyOid.of("company-1"))
                .build();
        UpdateProductRequest request = new UpdateProductRequest();
        request.setBarcode("7501234567890");
        when(productRepository.findById("p-1")).thenReturn(Optional.of(existing));
        when(productRepository.findByBarcode(eq(CompanyOid.of("company-1")), eq("7501234567890"), isNull(), eq(false)))
                .thenReturn(Optional.of(existing));
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("editor-1");
        when(productMapper.applyUpdate(any(), any(), eq("editor-1"), nullable(List.class))).thenReturn(existing);
        when(productRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(productMapper.toResponse(any())).thenReturn(new ProductResponse());

        productService.updateProduct("p-1", request);

        verify(productRepository).save(any());
    }

    @Test
    void updateProductRejectsABarcodeUsedByAnotherProduct() {
        Product existing = Product.builder()
                .id("p-1")
                .name("Cafe")
                .companyOid(CompanyOid.of("company-1"))
                .build();
        UpdateProductRequest request = new UpdateProductRequest();
        request.setBarcode("7501234567890");
        when(productRepository.findById("p-1")).thenReturn(Optional.of(existing));
        when(productRepository.findByBarcode(eq(CompanyOid.of("company-1")), eq("7501234567890"), isNull(), eq(false)))
                .thenReturn(Optional.of(Product.builder().id("other").name("Other").build()));

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> productService.updateProduct("p-1", request)
        );

        assertTrue(exception.getDetails().contains(ProductConstants.PRODUCT_BARCODE_ALREADY_EXISTS));
        verify(productRepository, never()).save(any());
    }

    @Test
    void updateProductClearsBarcodeWithoutCheckingUniqueness() {
        Product existing = Product.builder()
                .id("p-1")
                .name("Cafe")
                .barcode("7501234567890")
                .companyOid(CompanyOid.of("company-1"))
                .build();
        UpdateProductRequest request = new UpdateProductRequest();
        request.setBarcode("   ");
        when(productRepository.findById("p-1")).thenReturn(Optional.of(existing));
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("editor-1");
        when(productMapper.applyUpdate(any(), any(), eq("editor-1"), nullable(List.class))).thenReturn(existing);
        when(productRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(productMapper.toResponse(any())).thenReturn(new ProductResponse());

        productService.updateProduct("p-1", request);

        verify(productRepository, never()).findByBarcode(any(), any(), any(), eq(false));
        verify(productRepository).save(any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void createProductResolvesBranchNamesFromTheCatalog() {
        CreateProductRequest request = createRequest();
        request.setCompanyOid("company-1");
        request.setBranches(List.of(productBranch("branch-1", 4), productBranch("branch-2", 6)));
        stubCreateProduct("company-1");
        when(branchRepository.findNotDeletedByCompanyAndOid(CompanyOid.of("company-1"), "branch-1"))
                .thenReturn(Optional.of(branch("branch-1", "Centro", true)));
        when(branchRepository.findNotDeletedByCompanyAndOid(CompanyOid.of("company-1"), "branch-2"))
                .thenReturn(Optional.of(branch("branch-2", "Norte", true)));

        productService.createProduct(request);

        ArgumentCaptor<List<ProductBranch>> branchesCaptor = ArgumentCaptor.forClass(List.class);
        verify(productMapper).toEntity(
                any(), eq("1"), eq("user-1"), eq(CompanyOid.of("company-1")), branchesCaptor.capture()
        );
        List<ProductBranch> branches = branchesCaptor.getValue();
        assertEquals(2, branches.size());
        assertEquals("branch-1", branches.get(0).branchOid());
        assertEquals("Centro", branches.get(0).branchName());
        assertEquals(4, branches.get(0).quantity());
        assertEquals("branch-2", branches.get(1).branchOid());
        assertEquals("Norte", branches.get(1).branchName());
        assertEquals(6, branches.get(1).quantity());
    }

    @Test
    void createProductRejectsBranchesThatCannotBeResolved() {
        CreateProductRequest request = createRequest();
        request.setCompanyOid("company-1");
        request.setBranches(List.of(productBranch("branch-missing", 10)));
        stubCreateProductUntilBranches("company-1");
        when(branchRepository.findNotDeletedByCompanyAndOid(CompanyOid.of("company-1"), "branch-missing"))
                .thenReturn(Optional.empty());

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> productService.createProduct(request)
        );

        assertTrue(exception.getDetails().stream()
                .anyMatch(detail -> detail.contains(ProductConstants.PRODUCT_BRANCH_NOT_FOUND)));
        verify(productRepository, never()).save(any());
    }

    @Test
    void createProductRejectsAnInactiveBranch() {
        CreateProductRequest request = createRequest();
        request.setCompanyOid("company-1");
        request.setBranches(List.of(productBranch("branch-1", 10)));
        stubCreateProductUntilBranches("company-1");
        when(branchRepository.findNotDeletedByCompanyAndOid(CompanyOid.of("company-1"), "branch-1"))
                .thenReturn(Optional.of(branch("branch-1", "Centro", false)));

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> productService.createProduct(request)
        );

        assertTrue(exception.getDetails().stream()
                .anyMatch(detail -> detail.contains(ProductConstants.PRODUCT_BRANCH_NOT_FOUND)));
        verify(productRepository, never()).save(any());
    }

    @Test
    void createProductRejectsBranchesThatDoNotAddUpToTheStock() {
        CreateProductRequest request = createRequest();
        request.setCompanyOid("company-1");
        request.setBranches(List.of(productBranch("branch-1", 4), productBranch("branch-2", 5)));
        stubCreateProductUntilBranches("company-1");
        when(branchRepository.findNotDeletedByCompanyAndOid(CompanyOid.of("company-1"), "branch-1"))
                .thenReturn(Optional.of(branch("branch-1", "Centro", true)));
        when(branchRepository.findNotDeletedByCompanyAndOid(CompanyOid.of("company-1"), "branch-2"))
                .thenReturn(Optional.of(branch("branch-2", "Norte", true)));

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> productService.createProduct(request)
        );

        assertTrue(exception.getDetails().contains(ProductConstants.PRODUCT_BRANCH_STOCK_MISMATCH));
        verify(productRepository, never()).save(any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void updateProductComparesBranchesAgainstTheExistingStockWhenNoStockIsSent() {
        Product existing = Product.builder()
                .id("p-1")
                .name("Cafe")
                .stock(10)
                .code("42")
                .companyOid(CompanyOid.of("company-1"))
                .byUserOid("creator-1")
                .build();
        UpdateProductRequest request = new UpdateProductRequest();
        request.setBranches(List.of(productBranch("branch-1", 4), productBranch("branch-2", 6)));
        when(productRepository.findById("p-1")).thenReturn(Optional.of(existing));
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("editor-1");
        when(branchRepository.findNotDeletedByCompanyAndOid(CompanyOid.of("company-1"), "branch-1"))
                .thenReturn(Optional.of(branch("branch-1", "Centro", true)));
        when(branchRepository.findNotDeletedByCompanyAndOid(CompanyOid.of("company-1"), "branch-2"))
                .thenReturn(Optional.of(branch("branch-2", "Norte", true)));
        when(productMapper.applyUpdate(any(), any(), eq("editor-1"), nullable(List.class))).thenReturn(existing);
        when(productRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(productMapper.toResponse(any())).thenReturn(new ProductResponse());

        productService.updateProduct("p-1", request);

        ArgumentCaptor<List<ProductBranch>> branchesCaptor = ArgumentCaptor.forClass(List.class);
        verify(productMapper).applyUpdate(eq(existing), any(), eq("editor-1"), branchesCaptor.capture());
        assertEquals(2, branchesCaptor.getValue().size());
        assertEquals("Centro", branchesCaptor.getValue().get(0).branchName());
        assertEquals(6, branchesCaptor.getValue().get(1).quantity());
    }

    @Test
    void updateProductWithoutBranchesDoesNotResolveTheCatalog() {
        Product existing = Product.builder()
                .id("p-1")
                .name("Cafe")
                .stock(10)
                .code("42")
                .companyOid(CompanyOid.of("company-1"))
                .byUserOid("creator-1")
                .build();
        when(productRepository.findById("p-1")).thenReturn(Optional.of(existing));
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("editor-1");
        when(productMapper.applyUpdate(any(), any(), eq("editor-1"), nullable(List.class))).thenReturn(existing);
        when(productRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(productMapper.toResponse(any())).thenReturn(new ProductResponse());

        productService.updateProduct("p-1", new UpdateProductRequest());

        verify(branchRepository, never()).findNotDeletedByCompanyAndOid(any(), any());
        verify(productMapper).applyUpdate(eq(existing), any(), eq("editor-1"), isNull());
    }

    @Test
    void transferBranchStockLoadsProductsInASingleQueryAndSavesTheUpdatedOnes() {
        Product product = transferableProduct("p-1");
        BranchStockTransfer transfer = new BranchStockTransfer("p-1", "b-1", "b-2", 3, "Centro", "Norte");
        when(productRepository.findByIds(eq(CompanyOid.of("company-1")), any()))
                .thenReturn(List.of(product));
        when(productRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        List<Product> result = productService.transferBranchStock(
                CompanyOid.of("company-1"), List.of(transfer));

        assertEquals(1, result.size());
        assertEquals(7, branchQuantity(result.get(0), "b-1"));
        assertEquals(3, branchQuantity(result.get(0), "b-2"));
        verify(productRepository, times(1)).findByIds(any(), any());
        verify(productRepository, times(1)).save(any());
    }

    @Test
    void transferBranchStockRejectsWhenABatchedProductIsMissing() {
        BranchStockTransfer transfer = new BranchStockTransfer("missing", "b-1", "b-2", 1, "Centro", "Norte");
        when(productRepository.findByIds(any(), any())).thenReturn(List.of());

        assertThrows(ResourceNotFoundException.class, () -> productService.transferBranchStock(
                CompanyOid.of("company-1"), List.of(transfer)));
        verify(productRepository, never()).save(any());
    }

    @Test
    void revertBranchStockRestoresTheOriginAndDebitsTheDestination() {
        Product product = Product.builder()
                .id("p-1")
                .name("Cafe")
                .stock(10)
                .realCost(10.0)
                .unitRealCost(10.0)
                .unitPublicCost(15.0)
                .isActive(true)
                .byUserOid("user-1")
                .companyOid(CompanyOid.of("company-1"))
                .branches(List.of(
                        new ProductBranch("b-1", "Centro", 5),
                        new ProductBranch("b-2", "Norte", 5)
                ))
                .build();
        BranchStockTransfer transfer = new BranchStockTransfer("p-1", "b-1", "b-2", 2, "Centro", "Norte");
        when(productRepository.findByIds(any(), any())).thenReturn(List.of(product));
        when(productRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        List<Product> result = productService.revertBranchStock(
                CompanyOid.of("company-1"), List.of(transfer));

        assertEquals(1, result.size());
        assertEquals(7, branchQuantity(result.get(0), "b-1"));
        assertEquals(3, branchQuantity(result.get(0), "b-2"));
        verify(productRepository, times(1)).save(any());
    }

    @Test
    void revertBranchStockSkipsProductsThatNoLongerExist() {
        BranchStockTransfer transfer = new BranchStockTransfer("gone", "b-1", "b-2", 1, "Centro", "Norte");
        when(productRepository.findByIds(any(), any())).thenReturn(List.of());

        List<Product> result = productService.revertBranchStock(
                CompanyOid.of("company-1"), List.of(transfer));

        assertTrue(result.isEmpty());
        verify(productRepository, never()).save(any());
    }

    private Product transferableProduct(String id) {
        return Product.builder()
                .id(id)
                .name("Cafe")
                .stock(10)
                .realCost(10.0)
                .unitRealCost(10.0)
                .unitPublicCost(15.0)
                .isActive(true)
                .byUserOid("user-1")
                .companyOid(CompanyOid.of("company-1"))
                .branches(List.of(new ProductBranch("b-1", "Centro", 10)))
                .build();
    }

    private int branchQuantity(Product product, String branchOid) {
        return product.getBranches().stream()
                .filter(branch -> branch.branchOid().equals(branchOid))
                .mapToInt(ProductBranch::quantity)
                .sum();
    }

    private void stubCreateProduct(String companyOid) {
        stubCreateProductUntilBranches(companyOid);
        when(productRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(productMapper.toResponse(any())).thenReturn(new ProductResponse());
    }

    private void stubCreateProductUntilBranches(String companyOid) {
        when(authenticatedUserProvider.getCurrentUserEmail()).thenReturn("david@example.com");
        when(userRepository.findByEmail("david@example.com")).thenReturn(Optional.of(owner()));
        when(companyService.resolveCompanyOid(companyOid)).thenReturn(CompanyOid.of(companyOid));
        when(productRepository.findTopByOrderByCodeDesc()).thenReturn(Optional.empty());
    }

    private ProductBranchDto productBranch(String branchOid, Integer quantity) {
        ProductBranchDto branch = new ProductBranchDto();
        branch.setBranchOid(branchOid);
        branch.setQuantity(quantity);
        return branch;
    }

    private Branch branch(String id, String name, boolean isActive) {
        return Branch.builder()
                .id(id)
                .name(name)
                .companyOid("company-1")
                .isActive(isActive)
                .isDelete(false)
                .build();
    }
}
