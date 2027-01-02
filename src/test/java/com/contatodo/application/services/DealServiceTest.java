package com.contatodo.application.services;

import com.contatodo.application.dto.request.CreateDealRequest;
import com.contatodo.application.dto.request.UpdateDealRequest;
import com.contatodo.application.dto.response.DealResponse;
import com.contatodo.application.mapper.DealMapper;
import com.contatodo.application.port.ModulePermissionChecker;
import com.contatodo.application.validators.DealValidator;
import com.contatodo.shared.validators.FieldValidator;
import com.contatodo.domain.entities.Deal;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.model.ModulePermissionAction;
import com.contatodo.domain.repositories.DealRepository;
import com.contatodo.shared.constants.AuthConstants;
import com.contatodo.shared.constants.ModuleConstants;
import com.contatodo.shared.exceptions.AccessDeniedException;
import com.contatodo.shared.exceptions.InvalidRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the deal tiering rules.
 */
@ExtendWith(MockitoExtension.class)
class DealServiceTest {

    private static final String COMPANY_OID = "company-1";

    @Mock
    private DealRepository dealRepository;

    @Mock
    private CompanyService companyService;

    @Mock
    private ModulePermissionChecker modulePermissionChecker;

    private DealService dealService;

    @BeforeEach
    void setUp() {
        dealService = new DealService(
                dealRepository,
                new DealMapper(),
                companyService,
                new ConcurrentMapCacheManager(),
                new DealValidator(new FieldValidator()),
                modulePermissionChecker
        );
    }

    @Test
    void getOffersByProductReturnsEveryTierOrderedByQuantity() {
        when(companyService.resolveReadCompanyOid(COMPANY_OID)).thenReturn(CompanyOid.of(COMPANY_OID));
        when(dealRepository.findActiveByCompanyAndProduct(CompanyOid.of(COMPANY_OID), "product-1"))
                .thenReturn(List.of(deal("offer-5", 5d, 40d), deal("offer-2", 2d, 18d)));

        List<DealResponse> offers = dealService.getOffersByProduct(COMPANY_OID, "product-1");

        assertEquals(2, offers.size());
        assertEquals("offer-2", offers.get(0).getId());
        assertEquals("offer-5", offers.get(1).getId());
    }

    @Test
    void getOffersByProductCachesTheTierList() {
        when(companyService.resolveReadCompanyOid(COMPANY_OID)).thenReturn(CompanyOid.of(COMPANY_OID));
        when(dealRepository.findActiveByCompanyAndProduct(CompanyOid.of(COMPANY_OID), "product-1"))
                .thenReturn(List.of(deal("offer-2", 2d, 18d)));

        dealService.getOffersByProduct(COMPANY_OID, "product-1");
        dealService.getOffersByProduct(COMPANY_OID, "product-1");

        verify(dealRepository, times(1)).findActiveByCompanyAndProduct(CompanyOid.of(COMPANY_OID), "product-1");
    }

    @Test
    void getOffersByProductWorksWithoutModulePermission() {
        when(companyService.resolveReadCompanyOid(COMPANY_OID)).thenReturn(CompanyOid.of(COMPANY_OID));
        when(dealRepository.findActiveByCompanyAndProduct(CompanyOid.of(COMPANY_OID), "product-1"))
                .thenReturn(List.of());

        dealService.getOffersByProduct(COMPANY_OID, "product-1");

        verify(modulePermissionChecker, never()).requirePermission(any(), any());
    }

    @Test
    void getDealsByCompanyRequiresTheViewPermission() {
        doThrow(new AccessDeniedException(AuthConstants.ACCESS_DENIED))
                .when(modulePermissionChecker)
                .requirePermission(ModuleConstants.DEALS_LINK, ModulePermissionAction.VIEW);

        assertThrows(AccessDeniedException.class, () -> dealService.getDealsByCompany(COMPANY_OID));
        verify(companyService, never()).resolveReadCompanyOid(any());
    }

    @Test
    void createDealRejectsARepeatedQuantityForTheSameProduct() {
        when(companyService.resolveRequiredCompanyOid(COMPANY_OID)).thenReturn(CompanyOid.of(COMPANY_OID));
        when(dealRepository.findNotDeletedByCompanyAndProductAndQuantity(
                CompanyOid.of(COMPANY_OID), "product-1", 3d))
                .thenReturn(Optional.of(deal("existing", 3d, 10d)));

        assertThrows(InvalidRequestException.class, () -> dealService.createDeal(createRequest(3d, "uom-1")));

        verify(dealRepository, never()).save(any(Deal.class));
    }

    @Test
    void createDealAcceptsAnotherQuantityForTheSameProduct() {
        when(companyService.resolveRequiredCompanyOid(COMPANY_OID)).thenReturn(CompanyOid.of(COMPANY_OID));
        when(dealRepository.findNotDeletedByCompanyAndProductAndQuantity(
                CompanyOid.of(COMPANY_OID), "product-1", 4d))
                .thenReturn(Optional.empty());
        when(dealRepository.save(any(Deal.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DealResponse response = dealService.createDeal(createRequest(4d, "uom-1"));

        assertEquals(4d, response.getQuantity());
        assertEquals("product-1", response.getProductOid());

        ArgumentCaptor<Deal> captor = ArgumentCaptor.forClass(Deal.class);
        verify(dealRepository).save(captor.capture());
        assertEquals(4d, captor.getValue().getQuantity());
    }

    @Test
    void createDealIgnoresTheUnitOfMeasureWhenCheckingUniqueness() {
        when(companyService.resolveRequiredCompanyOid(COMPANY_OID)).thenReturn(CompanyOid.of(COMPANY_OID));
        when(dealRepository.findNotDeletedByCompanyAndProductAndQuantity(
                CompanyOid.of(COMPANY_OID), "product-1", 3d))
                .thenReturn(Optional.empty());
        when(dealRepository.save(any(Deal.class))).thenAnswer(invocation -> invocation.getArgument(0));

        dealService.createDeal(createRequest(3d, "a-different-unit"));

        verify(dealRepository).findNotDeletedByCompanyAndProductAndQuantity(
                CompanyOid.of(COMPANY_OID), "product-1", 3d);
    }

    @Test
    void updateDealRejectsAQuantityAlreadyUsedByAnotherDeal() {
        Deal existing = deal("deal-1", 2d, 18d);
        when(dealRepository.findById("deal-1")).thenReturn(Optional.of(existing));
        when(dealRepository.findNotDeletedByCompanyAndProductAndQuantity(
                CompanyOid.of(COMPANY_OID), "product-1", 5d))
                .thenReturn(Optional.of(deal("deal-2", 5d, 40d)));

        UpdateDealRequest request = new UpdateDealRequest();
        request.setQuantity(5d);

        assertThrows(InvalidRequestException.class, () -> dealService.updateDeal("deal-1", request));

        verify(dealRepository, never()).save(any(Deal.class));
    }

    private CreateDealRequest createRequest(Double quantity, String unitOfMeasureOid) {
        CreateDealRequest request = new CreateDealRequest();
        request.setCompanyOid(COMPANY_OID);
        request.setProductOid("product-1");
        request.setUnitOfMeasureOid(unitOfMeasureOid);
        request.setQuantity(quantity);
        request.setPrice(10d);
        return request;
    }

    private Deal deal(String id, Double quantity, Double price) {
        return Deal.builder()
                .id(id)
                .productOid("product-1")
                .unitOfMeasureOid("uom-1")
                .quantity(quantity)
                .price(price)
                .companyOid(COMPANY_OID)
                .createdDate(LocalDateTime.of(2026, 1, 1, 0, 0))
                .updateDate(LocalDateTime.of(2026, 1, 1, 0, 0))
                .isActive(true)
                .isDelete(false)
                .build();
    }
}
