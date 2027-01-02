package com.contatodo.application.services;

import com.contatodo.application.cache.ReadThroughCache;
import com.contatodo.application.dto.request.CreateExpenseRequest;
import com.contatodo.application.dto.request.TotalExpensesRequest;
import com.contatodo.application.dto.response.ExpenseResponse;
import com.contatodo.application.dto.response.TotalExpensesResponse;
import com.contatodo.application.mapper.ExpenseMapper;
import com.contatodo.application.port.ModulePermissionChecker;
import com.contatodo.application.validators.ExpenseValidator;
import com.contatodo.application.validators.UnitOfMeasureValidator;
import com.contatodo.domain.entities.Expense;
import com.contatodo.domain.model.ModulePermissionAction;
import com.contatodo.domain.repositories.ExpenseRepository;
import com.contatodo.shared.constants.ExpenseConstants;
import com.contatodo.shared.constants.ModuleConstants;
import com.contatodo.shared.constants.SaleConstants;
import com.contatodo.shared.constants.ValidationConstants;
import com.contatodo.domain.model.Money;
import com.contatodo.shared.exceptions.ResourceNotFoundException;
import com.contatodo.shared.exceptions.InvalidDateRangeException;
import com.contatodo.application.port.AuthenticatedUserProvider;
import com.contatodo.domain.model.CompanyOid;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Service containing expense business logic.
 */
@Service
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final ExpenseValidator expenseValidator;
    private final UnitOfMeasureValidator unitOfMeasureValidator;
    private final ExpenseMapper expenseMapper;
    private final AuthenticatedUserProvider authenticatedUserProvider;
    private final CompanyService companyService;
    private final ReadThroughCache readThroughCache;
    private final ModulePermissionChecker modulePermissionChecker;

    /**
     * Creates an expense service.
     *
     * @param expenseRepository Expense repository port.
     * @param expenseValidator Expense validator.
     * @param unitOfMeasureValidator Unit of measure validator.
     * @param expenseMapper Expense mapper.
     * @param authenticatedUserProvider Authenticated user provider.
     * @param companyService Company service used to resolve the owning company.
     * @param readThroughCache Cache invalidated by the writes.
     * @param modulePermissionChecker Module permission checker.
     */
    public ExpenseService(
            ExpenseRepository expenseRepository,
            ExpenseValidator expenseValidator,
            UnitOfMeasureValidator unitOfMeasureValidator,
            ExpenseMapper expenseMapper,
            AuthenticatedUserProvider authenticatedUserProvider,
            CompanyService companyService,
            ReadThroughCache readThroughCache,
            ModulePermissionChecker modulePermissionChecker
    ) {
        this.expenseRepository = expenseRepository;
        this.expenseValidator = expenseValidator;
        this.unitOfMeasureValidator = unitOfMeasureValidator;
        this.expenseMapper = expenseMapper;
        this.authenticatedUserProvider = authenticatedUserProvider;
        this.companyService = companyService;
        this.readThroughCache = readThroughCache;
        this.modulePermissionChecker = modulePermissionChecker;
    }

    /**
     * Creates a new expense.
     *
     * @param request Create expense request.
     * @return Created expense response.
     */
    public ExpenseResponse createExpense(CreateExpenseRequest request) {
        modulePermissionChecker.requirePermission(ModuleConstants.EXPENSES_LINK, ModulePermissionAction.CREATE);
        return registerExpense(request);
    }

    /**
     * Persists an expense without checking module permissions.
     *
     * <p>Intended for internal service-to-service calls whose caller has
     * already enforced permissions for its own module (for example,
     * {@link AcquisitionService} when registering a non-inventory-affecting
     * acquisition).</p>
     *
     * @param request Create expense request.
     * @return Created expense response.
     */
    ExpenseResponse registerExpense(CreateExpenseRequest request) {
        expenseValidator.validateCreateRequest(request);

        String userOid = authenticatedUserProvider.getCurrentUserOid();
        LocalDateTime expenseDate = resolveExpenseDate(request.getExpenseDate());
        CompanyOid companyOid = companyService.resolveCompanyOid(request.getCompanyOid());

        unitOfMeasureValidator.validateExist(companyOid, request.getUnitOfMeasure());

        Expense savedExpense = expenseRepository.save(
                expenseMapper.toEntity(request, userOid, expenseDate, companyOid));
        readThroughCache.evictCompany(
                SaleConstants.CACHE_SALES_HISTORY_SUMMARY,
                companyOid != null ? companyOid.value() : null
        );
        return expenseMapper.toResponse(savedExpense);
    }

    

    /**
     * Resolves the effective expense date, defaulting to now when absent.
     *
     * @param rawExpenseDate Raw ISO-8601 date text; may be null or empty.
     * @return Parsed expense date or the current timestamp.
     */
    private LocalDateTime resolveExpenseDate(String rawExpenseDate) {
        if (rawExpenseDate == null || rawExpenseDate.isEmpty()) {
            return LocalDateTime.now();
        }
        return LocalDateTime.parse(rawExpenseDate, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
    }

    /**
     * Retrieves all active and non-deleted expenses ordered from newest to oldest.
     *
     * @return List of expense responses.
     */
    public List<ExpenseResponse> getExpenses() {
        modulePermissionChecker.requirePermission(ModuleConstants.EXPENSES_LINK, ModulePermissionAction.VIEW);
        List<Expense> expenses = expenseRepository.findActiveAndNotDeletedOrderByCreatedDateDesc();
        return expenseMapper.toResponseList(expenses);
    }

    /**
     * Calculates the total expenses within a specified date range.
     *
     * @param request Total expenses request with start and end dates.
     * @return Total expenses response with the calculated sum.
     * @throws InvalidDateRangeException If the date range is invalid (startDate > endDate).
     */
    public TotalExpensesResponse getTotalExpensesByDateRange(TotalExpensesRequest request) {
        modulePermissionChecker.requirePermission(ModuleConstants.EXPENSES_LINK, ModulePermissionAction.VIEW);
        // Normalize dates
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(ExpenseConstants.DATE_TIME_FORMAT);
        
        LocalDateTime startDate = LocalDateTime.parse(
            request.getStartDate() + " " + ExpenseConstants.START_OF_DAY,
            formatter
        );
        
        LocalDateTime endDate = LocalDateTime.parse(
            request.getEndDate() + " " + ExpenseConstants.END_OF_DAY,
            formatter
        );

        // Validate date range
        if (startDate.isAfter(endDate)) {
            throw new InvalidDateRangeException(ValidationConstants.FIELD_INVALID_RANGE);
        }

        // Get expenses within date range
        List<Expense> expenses = expenseRepository.findActiveAndNotDeletedByDateRange(startDate, endDate);

        Money total = expenses.stream()
            .map(expense -> Money.of(expense.getAmount()))
            .reduce(Money.zero(), Money::add);

        return new TotalExpensesResponse(total.toDouble());
    }
}
