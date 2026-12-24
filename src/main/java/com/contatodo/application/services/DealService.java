package com.contatodo.application.services;

import com.contatodo.application.dto.request.CreateDealRequest;
import com.contatodo.application.dto.request.UpdateDealRequest;
import com.contatodo.application.dto.response.DealResponse;
import com.contatodo.application.mapper.DealMapper;
import com.contatodo.application.port.ModulePermissionChecker;
import com.contatodo.application.validators.DealValidator;
import com.contatodo.domain.entities.Deal;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.model.ModulePermissionAction;
import com.contatodo.domain.repositories.DealRepository;
import com.contatodo.shared.constants.DealConstants;
import com.contatodo.shared.constants.ModuleConstants;
import com.contatodo.shared.constants.ResponseConstants;
import com.contatodo.shared.exceptions.InvalidRequestException;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/**
 * Service containing deal business logic.
 */
@Service
public class DealService {

    private final DealRepository dealRepository;
    private final DealMapper dealMapper;
    private final CompanyService companyService;
    private final CacheManager cacheManager;
    private final DealValidator dealValidator;
    private final ModulePermissionChecker modulePermissionChecker;

    /**
     * Creates a deal service.
     *
     * @param dealRepository Deal repository port.
     * @param dealMapper Deal mapper.
     * @param companyService Company service used to resolve the owning company.
     * @param cacheManager Cache manager used to read and evict deal caches.
     * @param dealValidator Deal validator.
     * @param modulePermissionChecker Module permission checker.
     */
    public DealService(
            DealRepository dealRepository,
            DealMapper dealMapper,
            CompanyService companyService,
            CacheManager cacheManager,
            DealValidator dealValidator,
            ModulePermissionChecker modulePermissionChecker
    ) {
        this.dealRepository = dealRepository;
        this.dealMapper = dealMapper;
        this.companyService = companyService;
        this.cacheManager = cacheManager;
        this.dealValidator = dealValidator;
        this.modulePermissionChecker = modulePermissionChecker;
    }

    /**
     * Retrieves all non-deleted deals belonging to the specified company.
     *
     * @param requestedCompanyOid Company identifier supplied in the request, or {@code null} to resolve from the session token.
     * @return List of deal responses.
     */
    @SuppressWarnings("unchecked")
    public List<DealResponse> getDealsByCompany(String requestedCompanyOid) {
        modulePermissionChecker.requirePermission(ModuleConstants.DEALS_LINK, ModulePermissionAction.VIEW);
        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);

        Cache cache = cacheManager.getCache(DealConstants.CACHE_DEALS_BY_COMPANY);
        String key = companyKey(companyOid);
        if (cache != null) {
            Cache.ValueWrapper wrapper = cache.get(key);
            if (wrapper != null && wrapper.get() instanceof List<?>) {
                return (List<DealResponse>) wrapper.get();
            }
        }

        List<DealResponse> response = dealMapper.toResponseList(
                dealRepository.findByCompanyAndNotDeleted(companyOid)
        );
        if (cache != null) {
            cache.put(key, response);
        }
        return response;
    }

    /**
     * Retrieves all active and non-deleted deals belonging to the specified company.
     *
     * @param requestedCompanyOid Company identifier supplied in the request, or {@code null} to resolve from the session token.
     * @return List of active, non-deleted deal responses.
     */
    @SuppressWarnings("unchecked")
    public List<DealResponse> getActiveNotDeletedDealsByCompany(String requestedCompanyOid) {
        modulePermissionChecker.requirePermission(ModuleConstants.DEALS_LINK, ModulePermissionAction.VIEW);
        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);

        Cache cache = cacheManager.getCache(DealConstants.CACHE_ACTIVE_NOT_DELETED_DEALS_BY_COMPANY);
        String key = companyKey(companyOid);
        if (cache != null) {
            Cache.ValueWrapper wrapper = cache.get(key);
            if (wrapper != null && wrapper.get() instanceof List<?>) {
                return (List<DealResponse>) wrapper.get();
            }
        }

        List<DealResponse> response = dealMapper.toResponseList(
                dealRepository.findActiveNotDeletedByCompany(companyOid)
        );
        if (cache != null) {
            cache.put(key, response);
        }
        return response;
    }

    /**
     * Retrieves the active, non-deleted offers for the given company and product.
     *
     * <p>Offers are unique per product and quantity, so a product may expose
     * several tiers. The list is ordered by quantity ascending to make the
     * pricing progression stable for consumers.</p>
     *
     * @param requestedCompanyOid Company identifier supplied in the request, or {@code null} to resolve from the session token.
     * @param productOid Product identifier supplied in the request.
     * @return Offer responses, or an empty list when the product has none.
     */
    @SuppressWarnings("unchecked")
    public List<DealResponse> getOffersByProduct(String requestedCompanyOid, String productOid) {
        modulePermissionChecker.requirePermission(ModuleConstants.DEALS_LINK, ModulePermissionAction.VIEW);
        dealValidator.validateRequiredString(productOid, DealConstants.PRODUCT_OID_REQUIRED);
        CompanyOid companyOid = companyService.resolveReadCompanyOid(requestedCompanyOid);

        Cache cache = cacheManager.getCache(DealConstants.CACHE_DEAL_OFFERS_BY_PRODUCT);
        String key = offerKey(companyOid, productOid);
        if (cache != null) {
            Cache.ValueWrapper wrapper = cache.get(key);
            if (wrapper != null && wrapper.get() instanceof List<?>) {
                return (List<DealResponse>) wrapper.get();
            }
        }

        List<DealResponse> response = dealRepository.findActiveByCompanyAndProduct(companyOid, productOid)
                .stream()
                .sorted(Comparator.comparing(
                        Deal::getQuantity,
                        Comparator.nullsLast(Double::compareTo)
                ))
                .map(dealMapper::toResponse)
                .toList();
        if (cache != null) {
            cache.put(key, response);
        }
        return response;
    }

    /**
     * Creates a new deal.
     *
     * @param request Create deal request.
     * @return Created deal response.
     */
    public DealResponse createDeal(CreateDealRequest request) {
        modulePermissionChecker.requirePermission(ModuleConstants.DEALS_LINK, ModulePermissionAction.CREATE);
        dealValidator.validateCreateRequest(request);
        CompanyOid companyOid = companyService.resolveRequiredCompanyOid(request.getCompanyOid());

        if (existsDealForCompanyAndProductAndQuantity(
                companyOid, request.getProductOid(), request.getQuantity())) {
            throw new InvalidRequestException(
                    ResponseConstants.VALIDATION_ERROR_MESSAGE,
                    List.of(DealConstants.ALREADY_EXISTS_ERROR)
            );
        }

        LocalDateTime now = LocalDateTime.now();
        CreateDealRequest normalizedRequest = normalizeCreateRequest(request, companyOid.value());
        Deal savedDeal = dealRepository.save(dealMapper.toEntity(normalizedRequest, now));
        evictCaches(companyOid, savedDeal.getProductOid());
        return dealMapper.toResponse(savedDeal);
    }

    /**
     * Checks whether a non-deleted deal already exists for the given company,
     * product and quantity.
     *
     * @param companyOid Owning company.
     * @param productOid Product identifier.
     * @param quantity Deal quantity.
     * @return {@code true} when a non-deleted deal exists.
     */
    public boolean existsDealForCompanyAndProductAndQuantity(
            CompanyOid companyOid, String productOid, Double quantity) {
        return dealRepository.findNotDeletedByCompanyAndProductAndQuantity(companyOid, productOid, quantity)
                .isPresent();
    }

    /**
     * Updates an existing deal.
     *
     * @param oid Deal identifier.
     * @param request Update request.
     * @return Updated deal response.
     */
    public DealResponse updateDeal(String oid, UpdateDealRequest request) {
        modulePermissionChecker.requirePermission(ModuleConstants.DEALS_LINK, ModulePermissionAction.UPDATE);
        dealValidator.validateRequiredString(oid, DealConstants.OID_REQUIRED);
        if (request == null) {
            request = new UpdateDealRequest();
        }
        dealValidator.validateUpdateRequest(request);

        Deal existingDeal = dealRepository.findById(oid)
                .orElseThrow(() -> new InvalidRequestException(
                        ResponseConstants.VALIDATION_ERROR_MESSAGE,
                        List.of(DealConstants.NOT_FOUND_ERROR)
                ));

        if (request.getQuantity() != null && !request.getQuantity().equals(existingDeal.getQuantity())) {
            CompanyOid companyOid = CompanyOid.of(existingDeal.getCompanyOid());
            boolean duplicated = dealRepository.findNotDeletedByCompanyAndProductAndQuantity(
                            companyOid, existingDeal.getProductOid(), request.getQuantity())
                    .filter(deal -> !deal.getId().equals(existingDeal.getId()))
                    .isPresent();
            if (duplicated) {
                throw new InvalidRequestException(
                        ResponseConstants.VALIDATION_ERROR_MESSAGE,
                        List.of(DealConstants.ALREADY_EXISTS_ERROR)
                );
            }
        }

        LocalDateTime now = LocalDateTime.now();
        Deal updatedDeal = dealMapper.applyUpdate(existingDeal, request, now);
        Deal savedDeal = dealRepository.save(updatedDeal);
        evictCaches(CompanyOid.of(savedDeal.getCompanyOid()), savedDeal.getProductOid());
        return dealMapper.toResponse(savedDeal);
    }

    /**
     * Performs a soft deletion of a deal.
     *
     * @param oid Deal identifier.
     */
    public void deleteDeal(String oid) {
        modulePermissionChecker.requirePermission(ModuleConstants.DEALS_LINK, ModulePermissionAction.DELETE);
        dealValidator.validateRequiredString(oid, DealConstants.OID_REQUIRED);

        Deal existingDeal = dealRepository.findById(oid)
                .orElseThrow(() -> new InvalidRequestException(
                        ResponseConstants.VALIDATION_ERROR_MESSAGE,
                        List.of(DealConstants.NOT_FOUND_ERROR)
                ));

        Deal deletedDeal = existingDeal.markDeleted(LocalDateTime.now());
        Deal savedDeal = dealRepository.save(deletedDeal);
        evictCaches(CompanyOid.of(savedDeal.getCompanyOid()), savedDeal.getProductOid());
    }

    /**
     * Builds a normalized create request using the resolved company identifier.
     *
     * @param request Original create deal request.
     * @param resolvedCompanyOid Resolved owning company identifier.
     * @return Normalized create deal request.
     */
    private CreateDealRequest normalizeCreateRequest(CreateDealRequest request, String resolvedCompanyOid) {
        CreateDealRequest normalized = new CreateDealRequest();
        normalized.setCompanyOid(resolvedCompanyOid);
        normalized.setProductOid(request.getProductOid());
        normalized.setUnitOfMeasureOid(request.getUnitOfMeasureOid());
        normalized.setPrice(request.getPrice());
        normalized.setQuantity(request.getQuantity());
        return normalized;
    }

    /**
     * Evicts deal caches affected by a change in the given company and product.
     *
     * @param companyOid Owning company.
     * @param productOid Product identifier.
     */
    private void evictCaches(CompanyOid companyOid, String productOid) {
        Cache dealsCache = cacheManager.getCache(DealConstants.CACHE_DEALS_BY_COMPANY);
        if (dealsCache != null) {
            dealsCache.evict(companyKey(companyOid));
        }
        Cache activeNotDeletedDealsCache = cacheManager.getCache(DealConstants.CACHE_ACTIVE_NOT_DELETED_DEALS_BY_COMPANY);
        if (activeNotDeletedDealsCache != null) {
            activeNotDeletedDealsCache.evict(companyKey(companyOid));
        }
        Cache offerCache = cacheManager.getCache(DealConstants.CACHE_DEAL_OFFERS_BY_PRODUCT);
        if (offerCache != null) {
            offerCache.evict(offerKey(companyOid, productOid));
        }
    }

    /**
     * Builds the cache key for company-scoped deal entries.
     *
     * @param companyOid Owning company.
     * @return Cache key for the company.
     */
    private String companyKey(CompanyOid companyOid) {
        return companyOid != null ? companyOid.value() : "null";
    }

    /**
     * Builds the cache key for an offer lookup by company and product.
     *
     * @param companyOid Owning company.
     * @param productOid Product identifier.
     * @return Cache key for the offer lookup.
     */
    private String offerKey(CompanyOid companyOid, String productOid) {
        return companyKey(companyOid) + "::" + productOid;
    }
}
