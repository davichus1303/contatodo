package com.contatodo.application.services;

import com.contatodo.application.cache.CompanyCacheKey;
import com.contatodo.application.cache.ReadThroughCache;
import com.contatodo.application.cursor.CursorCodec;
import com.contatodo.application.cursor.CursorPageAssembler;
import com.contatodo.application.dto.request.CreateAcquisitionRequest;
import com.contatodo.application.dto.request.CreateExpenseRequest;
import com.contatodo.application.dto.response.AcquisitionResponse;
import com.contatodo.application.dto.response.AcquisitionSummaryResponse;
import com.contatodo.application.dto.response.CursorPageResponse;
import com.contatodo.application.mapper.AcquisitionMapper;
import com.contatodo.application.port.AuthenticatedUserProvider;
import com.contatodo.application.validators.AcquisitionValidator;
import com.contatodo.application.validators.UnitOfMeasureValidator;
import com.contatodo.domain.entities.Acquisition;
import com.contatodo.domain.entities.AcquisitionType;
import com.contatodo.domain.entities.Product;
import com.contatodo.domain.entities.UnitOfMeasure;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.repositories.AcquisitionRepository;
import com.contatodo.domain.repositories.AcquisitionTypeRepository;
import com.contatodo.domain.repositories.ProductRepository;
import com.contatodo.shared.constants.AcquisitionConstants;
import com.contatodo.shared.constants.AcquisitionTypeConstants;
import com.contatodo.shared.constants.CursorConstants;
import com.contatodo.shared.constants.ExpenseConstants;
import com.contatodo.shared.constants.ProductConstants;
import com.contatodo.shared.constants.ResponseConstants;
import com.contatodo.shared.constants.SaleConstants;
import com.contatodo.shared.exceptions.InvalidRequestException;
import com.contatodo.shared.exceptions.ResourceNotFoundException;
import com.contatodo.shared.utils.DateUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * Use case service orchestrating acquisition registration and queries.
 *
 * <p>An acquisition either affects inventory (delegated to
 * {@link ProductInventoryHandler}) or is recorded as an expense. This class
 * coordinates the flow without owning inventory rules itself.</p>
 */
@Service
public class AcquisitionService {


    private final AcquisitionRepository acquisitionRepository;
    private final ProductRepository productRepository;
    private final AcquisitionTypeRepository acquisitionTypeRepository;
    private final AcquisitionValidator acquisitionValidator;
    private final UnitOfMeasureValidator unitOfMeasureValidator;
    private final AcquisitionMapper acquisitionMapper;
    private final AuthenticatedUserProvider authenticatedUserProvider;
    private final CompanyService companyService;
    private final ExpenseService expenseService;
    private final ProductInventoryHandler productInventoryHandler;
    private final ReadThroughCache readThroughCache;

    /**
     * Creates an acquisition service.
     *
     * @param acquisitionRepository Acquisition repository port.
     * @param productRepository Product repository port.
     * @param acquisitionTypeRepository Acquisition type repository port.
     * @param acquisitionValidator Acquisition validator.
     * @param unitOfMeasureValidator Unit of measure validator.
     * @param acquisitionMapper Acquisition mapper.
     * @param authenticatedUserProvider Authenticated user provider.
     * @param expenseService Expense use case service.
     * @param productInventoryHandler Inventory side effects handler.
     * @param companyService Company service used to resolve the owning company.
     * @param readThroughCache Cache used by the paginated reads.
     */
    public AcquisitionService(
            AcquisitionRepository acquisitionRepository,
            ProductRepository productRepository,
            AcquisitionTypeRepository acquisitionTypeRepository,
            AcquisitionValidator acquisitionValidator,
            UnitOfMeasureValidator unitOfMeasureValidator,
            AcquisitionMapper acquisitionMapper,
            AuthenticatedUserProvider authenticatedUserProvider,
            ExpenseService expenseService,
            ProductInventoryHandler productInventoryHandler,
            CompanyService companyService,
            ReadThroughCache readThroughCache
    ) {
        this.acquisitionRepository = acquisitionRepository;
        this.productRepository = productRepository;
        this.acquisitionTypeRepository = acquisitionTypeRepository;
        this.acquisitionValidator = acquisitionValidator;
        this.unitOfMeasureValidator = unitOfMeasureValidator;
        this.acquisitionMapper = acquisitionMapper;
        this.authenticatedUserProvider = authenticatedUserProvider;
        this.companyService = companyService;
        this.expenseService = expenseService;
        this.productInventoryHandler = productInventoryHandler;
        this.readThroughCache = readThroughCache;
    }

    /**
     * Registers a new acquisition dispatching to the inventory or expense flow.
     *
     * @param request Create acquisition request.
     * @return Created acquisition response.
     */
    public AcquisitionResponse registerAcquisition(CreateAcquisitionRequest request) {
        String userOid = authenticatedUserProvider.getCurrentUserOid();
        CompanyOid companyOid = companyService.resolveCompanyOid(request.getCompanyOid());

        AcquisitionType acquisitionType = findAcquisitionType(request.getAcquisitionTypeOid(), companyOid);
        boolean affectsInventory = acquisitionType.affectsInventory();

        if (affectsInventory) {
            acquisitionValidator.validateCreateRequest(request);
        } else {
            acquisitionValidator.validateNonInventoryAffectingRequest(request);
        }

        unitOfMeasureValidator.validateExist(companyOid, request.getUnitOfMeasure());
        unitOfMeasureValidator.validateExist(companyOid, request.getUnitOfMeasures());

        if (affectsInventory) {
            AcquisitionResponse response = registerInventoryAffectingAcquisition(request, userOid, acquisitionType, companyOid);
            evictAcquisitionViews(companyOid, false);
            return response;
        }

        AcquisitionResponse response = registerNonInventoryAffectingAcquisition(request, userOid, acquisitionType, companyOid);
        evictAcquisitionViews(companyOid, true);
        return response;
    }

    /**
     * Retrieves acquisitions of a company within a date range.
     * If no date range is provided, returns today's acquisitions.
     *
     * <p>The company of the session scopes the read. A root session falls back
     * to the requested company so an operator can list the acquisitions of any
     * company.</p>
     *
     * @param requestedCompanyOid Company requested by the caller.
     * @param startDate Optional start date.
     * @param endDate Optional end date.
     * @return List of acquisition responses.
     */
    public List<AcquisitionResponse> getAcquisitions(String requestedCompanyOid, LocalDateTime startDate, LocalDateTime endDate) {
        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        List<Acquisition> acquisitions = acquisitionRepository.findByAcquisitionDateBetween(
                companyOid,
                resolveStartDate(startDate),
                resolveEndDate(endDate)
        );
        return toResponses(acquisitions);
    }

    /**
     * Retrieves one cursor page of acquisitions of a company within a date range.
     *
     * <p>The same company resolution and date range defaults as
     * {@link #getAcquisitions} apply, but only the requested page is returned.
     * Navigation is keyset based: {@code cursor} is the opaque boundary sent
     * back by a previous response and {@code direction} selects whether the
     * page moves forward or backward, so no page offset is ever skipped over.
     * Invalid parameters are rejected instead of silently ignored. Identical
     * reads are served from the cache until the range is written or the hourly
     * expiry is reached.</p>
     *
     * @param requestedCompanyOid Company requested by the caller.
     * @param startDate Optional start date.
     * @param endDate Optional end date.
     * @param cursor Opaque boundary cursor, null for the first page.
     * @param direction Navigation direction: {@code next} or {@code previous}.
     * @param size Page size.
     * @return One cursor page of acquisition responses.
     */
    public CursorPageResponse<AcquisitionResponse> getAcquisitionsPage(
            String requestedCompanyOid,
            LocalDateTime startDate,
            LocalDateTime endDate,
            String cursor,
            String direction,
            int size
    ) {
        String normalizedDirection = normalizeDirection(direction);
        validatePageParams(size, normalizedDirection);
        CursorCodec.Parts cursorParts = decodeCursor(cursor);
        LocalDateTime cursorDate = cursorParts != null ? parseCursorDate(cursorParts.value()) : null;
        String cursorId = cursorParts != null ? cursorParts.id() : null;
        boolean forward = CursorConstants.DIRECTION_NEXT.equals(normalizedDirection);

        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        LocalDateTime effectiveStart = resolveStartDate(startDate);
        LocalDateTime effectiveEnd = resolveEndDate(endDate);
        String cursorSignature = cursor != null ? cursor : "";
        CompanyCacheKey key = CompanyCacheKey.of(
                companyOid.value(),
                effectiveStart,
                effectiveEnd,
                normalizedDirection,
                cursorSignature,
                size
        );

        return readThroughCache.get(AcquisitionConstants.CACHE_ACQUISITIONS_PAGE, key, () -> {
            List<Acquisition> fetched = acquisitionRepository.findCursorPageByAcquisitionDateBetween(
                    companyOid,
                    effectiveStart,
                    effectiveEnd,
                    cursorDate,
                    cursorId,
                    size + 1,
                    forward
            );
            CursorPageAssembler.Assembly<Acquisition> assembly = CursorPageAssembler.assemble(
                    fetched,
                    size,
                    forward,
                    cursorId != null,
                    this::cursorOf
            );

            return new CursorPageResponse<>(
                    toResponses(assembly.content()),
                    size,
                    assembly.hasNext(),
                    assembly.hasPrevious(),
                    assembly.nextCursor(),
                    assembly.previousCursor()
            );
        });
    }

    /**
     * Builds the opaque cursor of an acquisition.
     *
     * @param acquisition Boundary acquisition.
     * @return Cursor carrying its date and identifier.
     */
    private String cursorOf(Acquisition acquisition) {
        LocalDateTime date = acquisition.getAcquisitionDate() != null
                ? acquisition.getAcquisitionDate()
                : LocalDateTime.now();
        return CursorCodec.encode(date.toString(), acquisition.getId());
    }

    /**
     * Normalizes the navigation direction, defaulting to forward.
     *
     * @param direction Requested direction, may be null or blank.
     * @return Canonical lowercase direction.
     */
    private String normalizeDirection(String direction) {
        return direction == null || direction.isBlank()
                ? CursorConstants.DIRECTION_NEXT
                : direction.toLowerCase();
    }

    /**
     * Decodes an opaque cursor.
     *
     * @param cursor Cursor supplied by the caller, may be null or blank.
     * @return Decoded parts, or null for the first page.
     * @throws InvalidRequestException when the cursor is present but malformed.
     */
    private CursorCodec.Parts decodeCursor(String cursor) {
        if (cursor == null || cursor.isBlank()) {
            return null;
        }
        return CursorCodec.decode(cursor).orElseThrow(this::invalidCursor);
    }

    /**
     * Parses the date carried by an acquisition cursor.
     *
     * @param value Raw cursor value.
     * @return Parsed date.
     * @throws InvalidRequestException when the value is not a valid timestamp.
     */
    private LocalDateTime parseCursorDate(String value) {
        try {
            return LocalDateTime.parse(value);
        } catch (DateTimeParseException exception) {
            throw invalidCursor();
        }
    }

    private InvalidRequestException invalidCursor() {
        return new InvalidRequestException(
                ResponseConstants.VALIDATION_ERROR_MESSAGE,
                List.of(CursorConstants.CURSOR_INVALID)
        );
    }

    /**
     * Computes the aggregated totals of the acquisitions within a date range.
     *
     * <p>The totals are computed over the whole range instead of the visible
     * page, so paginating the list does not skew them. Acquisitions whose type
     * affects inventory count as investment; the rest count as expenses.
     * Identical ranges are served from the cache until they are written or the
     * hourly expiry is reached.</p>
     *
     * @param requestedCompanyOid Company requested by the caller.
     * @param startDate Optional start date.
     * @param endDate Optional end date.
     * @return Aggregated totals of the range.
     */
    public AcquisitionSummaryResponse getAcquisitionsSummary(
            String requestedCompanyOid,
            LocalDateTime startDate,
            LocalDateTime endDate
    ) {
        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);
        LocalDateTime effectiveStart = resolveStartDate(startDate);
        LocalDateTime effectiveEnd = resolveEndDate(endDate);
        CompanyCacheKey key = CompanyCacheKey.of(companyOid.value(), effectiveStart, effectiveEnd);

        return readThroughCache.get(
                AcquisitionConstants.CACHE_ACQUISITIONS_SUMMARY,
                key,
                () -> summarizeAcquisitions(companyOid, effectiveStart, effectiveEnd)
        );
    }

    /**
     * Computes the totals of the given range from the stored acquisitions.
     *
     * @param companyOid Owning company.
     * @param startDate Effective start date.
     * @param endDate Effective end date.
     * @return Aggregated totals of the range.
     */
    private AcquisitionSummaryResponse summarizeAcquisitions(
            CompanyOid companyOid,
            LocalDateTime startDate,
            LocalDateTime endDate
    ) {
        List<Acquisition> acquisitions = acquisitionRepository.findByAcquisitionDateBetween(
                companyOid,
                startDate,
                endDate
        );

        Map<String, AcquisitionType> typesByOid = resolveAcquisitionTypes(acquisitions);

        double totalInvestment = 0.0;
        double totalExpenses = 0.0;
        for (Acquisition acquisition : acquisitions) {
            double realCost = acquisition.getRealCost() != null ? acquisition.getRealCost() : 0.0;
            AcquisitionType acquisitionType = typesByOid.get(acquisition.getAcquisitionTypeOid());
            if (acquisitionType != null && acquisitionType.affectsInventory()) {
                totalInvestment += realCost;
            } else {
                totalExpenses += realCost;
            }
        }

        return new AcquisitionSummaryResponse(totalInvestment, totalExpenses);
    }

    /**
     * Invalidates the cached views affected by a registered acquisition.
     *
     * <p>Inventory acquisitions change the product list; acquisitions recorded
     * as expenses also change the expense total of the sales history summary.</p>
     *
     * @param companyOid Owning company of the acquisition, may be null.
     * @param createsExpense Whether the acquisition was recorded as an expense.
     */
    private void evictAcquisitionViews(CompanyOid companyOid, boolean createsExpense) {
        String companyKey = companyOid != null ? companyOid.value() : null;
        readThroughCache.evictCompany(AcquisitionConstants.CACHE_ACQUISITIONS_PAGE, companyKey);
        readThroughCache.evictCompany(AcquisitionConstants.CACHE_ACQUISITIONS_SUMMARY, companyKey);
        readThroughCache.evictCompany(ProductConstants.CACHE_PRODUCTS_PAGE, companyKey);
        if (createsExpense) {
            readThroughCache.evictCompany(SaleConstants.CACHE_SALES_HISTORY_SUMMARY, companyKey);
        }
    }

    /**
     * Maps acquisition entities to responses enriching the product and
     * acquisition type names.
     *
     * @param acquisitions Acquisition entities.
     * @return Acquisition responses.
     */
    private List<AcquisitionResponse> toResponses(List<Acquisition> acquisitions) {
        Map<String, String> productNames = enrichNames(
                acquisitions, Acquisition::getProductOid, productRepository::findById, Product::getName);
        Map<String, String> acquisitionTypes = enrichNames(
                acquisitions, Acquisition::getAcquisitionTypeOid, acquisitionTypeRepository::findById,
                AcquisitionType::getName);
        return acquisitionMapper.toResponseList(acquisitions, productNames, acquisitionTypes);
    }

    /**
     * Validates the pagination parameters of the acquisitions page.
     *
     * @param size Page size.
     * @param direction Navigation direction.
     */
    private void validatePageParams(int size, String direction) {
        List<String> errors = new ArrayList<>();
        if (size < 1 || size > AcquisitionConstants.ACQUISITIONS_PAGE_MAX_SIZE) {
            errors.add(AcquisitionConstants.ACQUISITIONS_SIZE_INVALID);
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
     * Resolves the start date, defaulting to the start of today.
     *
     * @param startDate Requested start date, may be null.
     * @return Effective start date.
     */
    private LocalDateTime resolveStartDate(LocalDateTime startDate) {
        return startDate != null ? startDate : DateUtils.startOfDay(LocalDate.now());
    }

    /**
     * Resolves the end date, defaulting to the end of today.
     *
     * @param endDate Requested end date, may be null.
     * @return Effective end date.
     */
    private LocalDateTime resolveEndDate(LocalDateTime endDate) {
        return endDate != null ? endDate : DateUtils.endOfDay(LocalDate.now());
    }

    /**
     * Registers an acquisition that affects inventory.
     *
     * <p>The product creation or replenishment plus its cost history are
     * delegated to {@link ProductInventoryHandler}.</p>
     *
     * @param request Create acquisition request.
     * @param userOid User OID.
     * @param acquisitionType Acquisition type entity.
     * @return Created acquisition response.
     */
    private AcquisitionResponse registerInventoryAffectingAcquisition(
            CreateAcquisitionRequest request,
            String userOid,
            AcquisitionType acquisitionType,
            CompanyOid companyOid
    ) {
        String unitOfMeasureOid = resolveAcquisitionUnitOfMeasureOid(request);
        UnitOfMeasure unitOfMeasure = unitOfMeasureValidator.requireActive(companyOid, unitOfMeasureOid);

        ProductInventoryHandler.InventoryOutcome outcome =
                productInventoryHandler.applyToInventory(request, userOid, companyOid, unitOfMeasure.isPack());

        Acquisition acquisition = acquisitionMapper.toEntity(
                request,
                outcome.productOid(),
                userOid,
                outcome.averageUnitRealCost(),
                companyOid,
                outcome.packSize(),
                unitOfMeasureOid
        );
        Acquisition savedAcquisition = acquisitionRepository.save(acquisition);

        productInventoryHandler.recordCostHistory(
                outcome.productOid(), request, savedAcquisition, outcome);

        return acquisitionMapper.toResponse(savedAcquisition, outcome.productName(), acquisitionType.getName());
    }

    /**
     * Resolves the unit of measure identifier used by the inventory flow.
     *
     * @param request Create acquisition request.
     * @return The explicit unit of measure identifier, falling back to the
     *         acquisition unit of measure for legacy clients.
     */
    private String resolveAcquisitionUnitOfMeasureOid(CreateAcquisitionRequest request) {
        if (request.getUnitOfMeasureOid() != null && !request.getUnitOfMeasureOid().isBlank()) {
            return request.getUnitOfMeasureOid();
        }
        return request.getUnitOfMeasure();
    }

    /**
     * Registers an acquisition that does not affect inventory by creating an
     * expense for it.
     *
     * @param request Create acquisition request.
     * @param userOid User OID.
     * @param acquisitionType Acquisition type entity.
     * @return Created acquisition response.
     */
    private AcquisitionResponse registerNonInventoryAffectingAcquisition(
            CreateAcquisitionRequest request,
            String userOid,
            AcquisitionType acquisitionType,
            CompanyOid companyOid
    ) {
        Acquisition acquisition = acquisitionMapper.toEntity(request, null, userOid, 0.0, companyOid);
        Acquisition savedAcquisition = acquisitionRepository.save(acquisition);

        CreateExpenseRequest expenseRequest = new CreateExpenseRequest();
        expenseRequest.setAcquisitionOid(savedAcquisition.getId());
        expenseRequest.setAcquisitionTypeOid(acquisitionType.getId());
        expenseRequest.setCompanyOid(companyOid != null ? companyOid.value() : null);
        expenseRequest.setName(request.getProductName());
        expenseRequest.setUnitOfMeasure(request.getUnitOfMeasure());
        expenseRequest.setQuantity(request.getQuantity() != null ? request.getQuantity() : 1);
        expenseRequest.setAmount(request.getRealCost());
        expenseRequest.setCurrency(ExpenseConstants.DEFAULT_CURRENCY);
        expenseRequest.setExpenseDate(formatIso(savedAcquisition.getAcquisitionDate()));

        expenseService.createExpense(expenseRequest);

        return acquisitionMapper.toResponse(savedAcquisition, request.getProductName(), acquisitionType.getName());
    }

    /**
     * Finds an acquisition type by identifier.
     *
     * @param acquisitionTypeOid Acquisition type identifier.
     * @return Acquisition type entity.
     * @throws ResourceNotFoundException if the type does not exist.
     */
    private AcquisitionType findAcquisitionType(String acquisitionTypeOid, CompanyOid companyOid) {
        if (companyOid == null) {
            return acquisitionTypeRepository.findById(acquisitionTypeOid)
                    .orElseThrow(() -> new ResourceNotFoundException(AcquisitionTypeConstants.NOT_FOUND_ERROR));
        }
        return acquisitionTypeRepository.findByIdAndCompanyOrGlobal(acquisitionTypeOid, companyOid)
                .orElseThrow(() -> new ResourceNotFoundException(AcquisitionTypeConstants.NOT_FOUND_ERROR));
    }

    

    /**
     * Resolves a name map for a related entity, looking each OID up at most once.
     *
     * @param acquisitions List of acquisitions.
     * @param oidExtractor Extracts the related OID from an acquisition.
     * @param finder Looks up the related entity by OID.
     * @param nameExtractor Extracts the related entity name.
     * @param <T> Related entity type.
     * @return Map of related OIDs to names.
     */
    private <T> Map<String, String> enrichNames(
            List<Acquisition> acquisitions,
            Function<Acquisition, String> oidExtractor,
            Function<String, Optional<T>> finder,
            Function<T, String> nameExtractor
    ) {
        Map<String, String> names = new HashMap<>();
        for (Acquisition acquisition : acquisitions) {
            String oid = oidExtractor.apply(acquisition);
            if (oid != null && !names.containsKey(oid)) {
                finder.apply(oid).ifPresent(entity -> names.put(oid, nameExtractor.apply(entity)));
            }
        }
        return names;
    }

    /**
     * Resolves the acquisition types referenced by the given acquisitions,
     * looking each OID up at most once.
     *
     * @param acquisitions List of acquisitions.
     * @return Map of acquisition type OIDs to entities.
     */
    private Map<String, AcquisitionType> resolveAcquisitionTypes(List<Acquisition> acquisitions) {
        Map<String, AcquisitionType> types = new HashMap<>();
        for (Acquisition acquisition : acquisitions) {
            String oid = acquisition.getAcquisitionTypeOid();
            if (oid != null && !types.containsKey(oid)) {
                acquisitionTypeRepository.findById(oid).ifPresent(type -> types.put(oid, type));
            }
        }
        return types;
    }

    /**
     * Formats a timestamp using the ISO-8601 local date time pattern.
     *
     * @param dateTime Timestamp to format.
     * @return Formatted text, or the current timestamp when null.
     */
    private String formatIso(LocalDateTime dateTime) {
        DateTimeFormatter formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
        return (dateTime != null ? dateTime : LocalDateTime.now()).format(formatter);
    }
}
