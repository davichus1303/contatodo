package com.contatodo.application.services;

import com.contatodo.application.cache.CompanyCacheKey;
import com.contatodo.application.cache.ReadThroughCache;
import com.contatodo.application.dto.request.CreateExpenseRequest;
import com.contatodo.application.dto.response.ExpenseResponse;
import com.contatodo.application.mapper.ExpenseMapper;
import com.contatodo.application.port.AuthenticatedUserProvider;
import com.contatodo.application.port.ModulePermissionChecker;
import com.contatodo.application.validators.ExpenseValidator;
import com.contatodo.application.validators.UnitOfMeasureValidator;
import com.contatodo.domain.entities.Expense;
import com.contatodo.domain.entities.UnitOfMeasure;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.shared.constants.SaleConstants;
import com.contatodo.shared.exceptions.InvalidRequestException;
import com.contatodo.shared.exceptions.ResourceNotFoundException;
import com.contatodo.domain.repositories.ExpenseRepository;
import com.contatodo.domain.repositories.UnitOfMeasureRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the company attribution rule on {@link ExpenseService}:
 * the company is always taken from the session, and is left null when the
 * token carries no company claim.
 */
@ExtendWith(MockitoExtension.class)
class ExpenseServiceTest {

    @Mock
    private ExpenseRepository expenseRepository;

    @Mock
    private ExpenseValidator expenseValidator;

    @Mock
    private UnitOfMeasureRepository unitOfMeasureRepository;

    private UnitOfMeasureValidator unitOfMeasureValidator;

    @Mock
    private ExpenseMapper expenseMapper;

    @Mock
    private AuthenticatedUserProvider authenticatedUserProvider;

    @Mock
    private CompanyService companyService;

    @Mock
    private ModulePermissionChecker modulePermissionChecker;

    private ExpenseService expenseService;
    private ReadThroughCache readThroughCache;

    @BeforeEach
    void setUp() {
        unitOfMeasureValidator = new UnitOfMeasureValidator(unitOfMeasureRepository);
        readThroughCache = new ReadThroughCache(new ConcurrentMapCacheManager());
        expenseService = new ExpenseService(
                expenseRepository, expenseValidator, unitOfMeasureValidator, expenseMapper,
                authenticatedUserProvider, companyService,
                readThroughCache, modulePermissionChecker
        );
    }

    private void stubActiveUnit(CompanyOid companyOid) {
        when(unitOfMeasureRepository.findActiveByCompany(companyOid))
                .thenReturn(List.of(UnitOfMeasure.builder()
                        .id("uom-1")
                        .name("Pieza")
                        .abrev("pza")
                        .companyOid(companyOid != null ? companyOid.value() : null)
                        .isActive(true)
                        .isDeleted(false)
                        .build()));
    }

    private CreateExpenseRequest request() {
        CreateExpenseRequest request = new CreateExpenseRequest();
        request.setAmount(100.0);
        request.setName("Papeleria");
        request.setUnitOfMeasure("uom-1");
        return request;
    }

    @Test
    void createExpenseUsesTheCompanyFromTheToken() {
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("user-1");
        when(companyService.resolveCompanyOid(any())).thenReturn(CompanyOid.of("company-1"));
        stubActiveUnit(CompanyOid.of("company-1"));
        when(expenseMapper.toEntity(any(), eq("user-1"), any(), eq(CompanyOid.of("company-1"))))
                .thenReturn(mock(Expense.class));
        when(expenseRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(expenseMapper.toResponse(any())).thenReturn(new ExpenseResponse());

        expenseService.createExpense(request());

        verify(expenseMapper).toEntity(any(), eq("user-1"), any(), eq(CompanyOid.of("company-1")));
    }

    @Test
    void createExpenseInvalidatesTheCachedSalesHistorySummaryOfItsCompany() {
        CompanyOid companyOid = CompanyOid.of("company-1");
        CompanyCacheKey key = CompanyCacheKey.of(companyOid.value(), "range");
        readThroughCache.get(SaleConstants.CACHE_SALES_HISTORY_SUMMARY, key, () -> "cached");

        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("user-1");
        when(companyService.resolveCompanyOid(any())).thenReturn(companyOid);
        stubActiveUnit(companyOid);
        when(expenseMapper.toEntity(any(), eq("user-1"), any(), eq(companyOid)))
                .thenReturn(mock(Expense.class));
        when(expenseRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(expenseMapper.toResponse(any())).thenReturn(new ExpenseResponse());

        expenseService.createExpense(request());

        assertEquals("reloaded", readThroughCache.get(
                SaleConstants.CACHE_SALES_HISTORY_SUMMARY, key, () -> "reloaded"));
    }

    @Test
    void createExpenseRejectsARequestedCompanyThatDoesNotExist() {
        CreateExpenseRequest request = request();
        request.setCompanyOid("company-404");
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("user-1");
        when(companyService.resolveCompanyOid("company-404")).thenThrow(
                new ResourceNotFoundException("Company is not available. Id: company-404")
        );

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> expenseService.createExpense(request)
        );

        assertTrue(exception.getMessage().contains("company-404"));
        verify(expenseRepository, never()).save(any());
    }

    @Test
    void createExpenseUsesTheRequestedCompanyWhenTheTokenHasNone() {
        CreateExpenseRequest request = request();
        request.setCompanyOid("company-9");
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("user-1");
        when(companyService.resolveCompanyOid("company-9")).thenReturn(CompanyOid.of("company-9"));
        stubActiveUnit(CompanyOid.of("company-9"));
        when(expenseMapper.toEntity(any(), eq("user-1"), any(), eq(CompanyOid.of("company-9"))))
                .thenReturn(mock(Expense.class));
        when(expenseRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(expenseMapper.toResponse(any())).thenReturn(new ExpenseResponse());

        expenseService.createExpense(request);

        verify(expenseMapper).toEntity(any(), eq("user-1"), any(), eq(CompanyOid.of("company-9")));
    }

    @Test
    void createExpenseIgnoresTheRequestedCompanyWhenTheTokenHasOne() {
        CreateExpenseRequest request = request();
        request.setCompanyOid("company-9");
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("user-1");
        when(companyService.resolveCompanyOid("company-9")).thenReturn(CompanyOid.of("company-1"));
        stubActiveUnit(CompanyOid.of("company-1"));
        when(expenseMapper.toEntity(any(), eq("user-1"), any(), eq(CompanyOid.of("company-1"))))
                .thenReturn(mock(Expense.class));
        when(expenseRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(expenseMapper.toResponse(any())).thenReturn(new ExpenseResponse());

        expenseService.createExpense(request);

        verify(expenseMapper).toEntity(any(), eq("user-1"), any(), eq(CompanyOid.of("company-1")));
    }

    @Test
    void createExpenseLeavesTheCompanyNullWhenTheTokenCarriesNoCompany() {
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("user-1");
        stubActiveUnit(null);
        ArgumentCaptor<CompanyOid> captor = ArgumentCaptor.forClass(CompanyOid.class);
        when(expenseMapper.toEntity(any(), eq("user-1"), any(), captor.capture()))
                .thenReturn(mock(Expense.class));
        when(expenseRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(expenseMapper.toResponse(any())).thenReturn(new ExpenseResponse());

        expenseService.createExpense(request());

        assertNull(captor.getValue());
    }

    @Test
    void createExpenseRejectsAnUnknownUnitOfMeasure() {
        CreateExpenseRequest request = request();
        request.setUnitOfMeasure("uom-missing");
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("user-1");
        when(companyService.resolveCompanyOid(any())).thenReturn(CompanyOid.of("company-1"));
        when(unitOfMeasureRepository.findActiveByCompany(CompanyOid.of("company-1")))
                .thenReturn(List.of());

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> expenseService.createExpense(request)
        );

        assertTrue(exception.getDetails().contains("Unit of measure not found: uom-missing"));
        verify(expenseRepository, never()).save(any());
    }
}
