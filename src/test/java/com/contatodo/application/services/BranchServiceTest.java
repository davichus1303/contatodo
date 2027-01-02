package com.contatodo.application.services;

import com.contatodo.application.dto.request.CreateBranchRequest;
import com.contatodo.application.dto.request.UpdateBranchRequest;
import com.contatodo.application.dto.response.BranchResponse;
import com.contatodo.application.mapper.BranchMapper;
import com.contatodo.application.port.AuthenticatedUserProvider;
import com.contatodo.application.port.ModulePermissionChecker;
import com.contatodo.application.validators.BranchValidator;
import com.contatodo.domain.entities.Branch;
import com.contatodo.domain.entities.User;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.model.ModulePermissionAction;
import com.contatodo.domain.repositories.BranchRepository;
import com.contatodo.domain.repositories.ProductRepository;
import com.contatodo.domain.repositories.UserRepository;
import com.contatodo.shared.constants.AuthConstants;
import com.contatodo.shared.constants.BranchConstants;
import com.contatodo.shared.constants.ModuleConstants;
import com.contatodo.shared.exceptions.AccessDeniedException;
import com.contatodo.shared.exceptions.InvalidRequestException;
import com.contatodo.shared.exceptions.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link BranchService}.
 */
@ExtendWith(MockitoExtension.class)
class BranchServiceTest {

    @Mock
    private BranchRepository branchRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private BranchMapper branchMapper;

    @Mock
    private BranchValidator branchValidator;

    @Mock
    private CompanyService companyService;

    @Mock
    private AuthenticatedUserProvider authenticatedUserProvider;

    @Mock
    private ModulePermissionChecker modulePermissionChecker;

    @Mock
    private ProductService productService;

    private BranchService branchService;

    @BeforeEach
    void setUp() {
        branchService = new BranchService(
                branchRepository,
                productRepository,
                userRepository,
                branchMapper,
                branchValidator,
                companyService,
                authenticatedUserProvider,
                modulePermissionChecker,
                productService
        );
        lenient().when(companyService.resolveTargetCompanyOid(any(), any())).thenAnswer(invocation -> {
            CompanyOid sourceCompanyOid = invocation.getArgument(0);
            String bodyCompanyOid = invocation.getArgument(1);
            if (bodyCompanyOid == null || bodyCompanyOid.isBlank()) {
                return sourceCompanyOid;
            }
            return companyService.resolveRequiredCompanyOid(bodyCompanyOid);
        });
    }

    @Test
    void getBranchesResolvesTheCompanyAndReturnsEveryNonDeletedBranch() {
        Branch branch = branch();
        BranchResponse response = response();
        when(companyService.resolveReadCompanyOid("param-company"))
                .thenReturn(CompanyOid.of("resolved-company"));
        when(branchRepository.findAllNotDeletedByCompany(CompanyOid.of("resolved-company")))
                .thenReturn(List.of(branch));
        when(branchMapper.toResponseList(List.of(branch))).thenReturn(List.of(response));

        List<BranchResponse> result = branchService.getBranches("param-company");

        assertEquals(List.of(response), result);
        verify(branchRepository).findAllNotDeletedByCompany(CompanyOid.of("resolved-company"));
    }

    @Test
    void getActiveBranchesUsesTheActiveRepositoryQuery() {
        Branch branch = branch();
        BranchResponse response = response();
        when(companyService.resolveReadCompanyOid("param-company"))
                .thenReturn(CompanyOid.of("resolved-company"));
        when(branchRepository.findActiveByCompany(CompanyOid.of("resolved-company")))
                .thenReturn(List.of(branch));
        when(branchMapper.toResponseList(List.of(branch))).thenReturn(List.of(response));

        List<BranchResponse> result = branchService.getActiveBranches("param-company");

        assertEquals(List.of(response), result);
        verify(branchRepository).findActiveByCompany(CompanyOid.of("resolved-company"));
        verify(branchRepository, never()).findAllNotDeletedByCompany(any());
    }

    @Test
    void getActiveBranchesWorksWithoutModulePermission() {
        when(companyService.resolveReadCompanyOid("param-company"))
                .thenReturn(CompanyOid.of("resolved-company"));
        when(branchRepository.findActiveByCompany(CompanyOid.of("resolved-company")))
                .thenReturn(List.of());
        when(branchMapper.toResponseList(List.of())).thenReturn(List.of());

        branchService.getActiveBranches("param-company");

        verify(modulePermissionChecker, never()).requirePermission(any(), any());
    }

    @Test
    void getBranchesRequiresTheViewPermission() {
        doThrow(new AccessDeniedException(AuthConstants.ACCESS_DENIED))
                .when(modulePermissionChecker)
                .requirePermission(ModuleConstants.BRANCH_LINK, ModulePermissionAction.VIEW);

        assertThrows(AccessDeniedException.class, () -> branchService.getBranches("param-company"));
        verify(companyService, never()).resolveReadCompanyOid(any());
    }

    @Test
    void getBranchesPropagatesAnUnresolvableCompany() {
        when(companyService.resolveReadCompanyOid(any()))
                .thenThrow(new ResourceNotFoundException(AuthConstants.COMPANY_CONTEXT_REQUIRED));

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> branchService.getBranches("anything")
        );

        assertEquals(AuthConstants.COMPANY_CONTEXT_REQUIRED, exception.getMessage());
        verify(branchRepository, never()).findAllNotDeletedByCompany(any());
    }

    @Test
    void createBranchChecksUniquenessAndSavesTheMappedBranch() {
        CreateBranchRequest request = createRequest();
        Branch entity = branch();
        Branch saved = branch();
        BranchResponse response = response();
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(branchRepository.findNotDeletedByCompanyAndName(CompanyOid.of("company-1"), "Downtown"))
                .thenReturn(Optional.empty());
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("user-1");
        when(branchMapper.toEntity(request, "company-1", "user-1")).thenReturn(entity);
        when(branchRepository.save(entity)).thenReturn(saved);
        when(branchMapper.toResponse(saved)).thenReturn(response);

        BranchResponse result = branchService.createBranch(request);

        assertEquals(response, result);
        verify(branchRepository).findNotDeletedByCompanyAndName(CompanyOid.of("company-1"), "Downtown");
        verify(branchRepository).save(entity);
    }

    @Test
    void createBranchRejectsAnExistingNameWithoutSaving() {
        CreateBranchRequest request = createRequest();
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(branchRepository.findNotDeletedByCompanyAndName(CompanyOid.of("company-1"), "Downtown"))
                .thenReturn(Optional.of(branch()));

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> branchService.createBranch(request)
        );

        assertEquals(List.of(BranchConstants.NAME_ALREADY_EXISTS_ERROR), exception.getDetails());
        verify(branchMapper, never()).toEntity(any(), any(), any());
        verify(branchRepository, never()).save(any());
    }

    @Test
    void createBranchFormatsAPersistenceFailure() {
        CreateBranchRequest request = createRequest();
        Branch entity = branch();
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(branchRepository.findNotDeletedByCompanyAndName(CompanyOid.of("company-1"), "Downtown"))
                .thenReturn(Optional.empty());
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("user-1");
        when(branchMapper.toEntity(request, "company-1", "user-1")).thenReturn(entity);
        when(branchRepository.save(entity)).thenThrow(new RuntimeException("database down"));

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> branchService.createBranch(request)
        );

        assertEquals(List.of(BranchConstants.CREATE_ERROR), exception.getDetails());
    }

    @Test
    void createBranchTransfersProductsWhenFlagIsTrue() {
        CreateBranchRequest request = createRequest();
        request.setTransferProducts(true);
        Branch entity = branch();
        Branch saved = branch();
        BranchResponse response = response();
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(branchRepository.findNotDeletedByCompanyAndName(CompanyOid.of("company-1"), "Downtown"))
                .thenReturn(Optional.empty());
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("user-1");
        when(branchMapper.toEntity(request, "company-1", "user-1")).thenReturn(entity);
        when(branchRepository.save(entity)).thenReturn(saved);
        when(branchMapper.toResponse(saved)).thenReturn(response);

        BranchResponse result = branchService.createBranch(request);

        assertEquals(response, result);
        verify(productService).transferProductsToNewBranch(CompanyOid.of("company-1"), saved);
    }

    @Test
    void createBranchDoesNotTransferProductsWhenFlagIsFalse() {
        CreateBranchRequest request = createRequest();
        request.setTransferProducts(false);
        Branch entity = branch();
        Branch saved = branch();
        BranchResponse response = response();
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(branchRepository.findNotDeletedByCompanyAndName(CompanyOid.of("company-1"), "Downtown"))
                .thenReturn(Optional.empty());
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("user-1");
        when(branchMapper.toEntity(request, "company-1", "user-1")).thenReturn(entity);
        when(branchRepository.save(entity)).thenReturn(saved);
        when(branchMapper.toResponse(saved)).thenReturn(response);

        branchService.createBranch(request);

        verify(productService, never()).transferProductsToNewBranch(any(), any());
    }

    @Test
    void createBranchDoesNotTransferProductsWhenFlagIsNull() {
        CreateBranchRequest request = createRequest();
        request.setTransferProducts(null);
        Branch entity = branch();
        Branch saved = branch();
        BranchResponse response = response();
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(branchRepository.findNotDeletedByCompanyAndName(CompanyOid.of("company-1"), "Downtown"))
                .thenReturn(Optional.empty());
        when(authenticatedUserProvider.getCurrentUserOid()).thenReturn("user-1");
        when(branchMapper.toEntity(request, "company-1", "user-1")).thenReturn(entity);
        when(branchRepository.save(entity)).thenReturn(saved);
        when(branchMapper.toResponse(saved)).thenReturn(response);

        branchService.createBranch(request);

        verify(productService, never()).transferProductsToNewBranch(any(), any());
    }

    @Test
    void updateBranchUsesTheValidatedObjectAppliesChangesAndSaves() {
        UpdateBranchRequest request = new UpdateBranchRequest();
        request.setName("North");
        Branch existing = branch();
        Branch updated = branch();
        BranchResponse response = response();
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(branchValidator.requireExisting(CompanyOid.of("company-1"), "b-1")).thenReturn(existing);
        when(branchMapper.applyUpdate(existing, request, "company-1")).thenReturn(updated);
        when(branchRepository.save(updated)).thenReturn(updated);
        when(branchMapper.toResponse(updated)).thenReturn(response);

        BranchResponse result = branchService.updateBranch("b-1", "company-1", request);

        assertEquals(response, result);
        verify(branchValidator).requireExisting(CompanyOid.of("company-1"), "b-1");
        verify(branchMapper).applyUpdate(existing, request, "company-1");
        verify(branchRepository).save(updated);
    }

    @Test
    void updateBranchAllowsChangingTheCompanyForAnUnscopedSession() {
        UpdateBranchRequest request = new UpdateBranchRequest();
        request.setCompanyOid("company-2");
        Branch existing = branch();
        Branch updated = branch();
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(companyService.resolveRequiredCompanyOid("company-2")).thenReturn(CompanyOid.of("company-2"));
        when(branchValidator.requireExisting(CompanyOid.of("company-1"), "b-1")).thenReturn(existing);
        when(branchMapper.applyUpdate(existing, request, "company-2")).thenReturn(updated);
        when(branchRepository.save(updated)).thenReturn(updated);
        when(branchMapper.toResponse(updated)).thenReturn(response());

        branchService.updateBranch("b-1", "company-1", request);

        verify(branchMapper).applyUpdate(existing, request, "company-2");
    }

    @Test
    void updateBranchRejectsAMissingBranchWithoutSaving() {
        UpdateBranchRequest request = new UpdateBranchRequest();
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(branchValidator.requireExisting(CompanyOid.of("company-1"), "b-9"))
                .thenThrow(new InvalidRequestException(
                        com.contatodo.shared.constants.ResponseConstants.VALIDATION_ERROR_MESSAGE,
                        List.of(BranchConstants.NOT_FOUND_ERROR)
                ));

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> branchService.updateBranch("b-9", "company-1", request)
        );

        assertEquals(List.of(BranchConstants.NOT_FOUND_ERROR), exception.getDetails());
        verify(branchRepository, never()).save(any());
    }

    @Test
    void updateBranchFormatsAPersistenceFailure() {
        UpdateBranchRequest request = new UpdateBranchRequest();
        Branch existing = branch();
        Branch updated = branch();
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(branchValidator.requireExisting(CompanyOid.of("company-1"), "b-1")).thenReturn(existing);
        when(branchMapper.applyUpdate(existing, request, "company-1")).thenReturn(updated);
        when(branchRepository.save(updated)).thenThrow(new RuntimeException("database down"));

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> branchService.updateBranch("b-1", "company-1", request)
        );

        assertEquals(List.of(BranchConstants.UPDATE_ERROR), exception.getDetails());
    }

    @Test
    void deleteBranchMarksTheValidatedObjectAsDeleted() {
        Branch existing = branch();
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(branchValidator.requireExisting(CompanyOid.of("company-1"), "b-1")).thenReturn(existing);

        branchService.deleteBranch("b-1", "company-1");

        ArgumentCaptor<Branch> captor = ArgumentCaptor.forClass(Branch.class);
        verify(branchRepository).save(captor.capture());
        Branch saved = captor.getValue();
        assertEquals("b-1", saved.getId());
        assertTrue(saved.getIsDelete());
        assertFalse(saved.getIsActive());
        assertTrue(saved.getUpdatedDate().isAfter(existing.getUpdatedDate()));
    }

    @Test
    void deleteBranchRejectsDeletionWhenAProductHasStockInTheBranch() {
        Branch existing = branch();
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(branchValidator.requireExisting(CompanyOid.of("company-1"), "b-1")).thenReturn(existing);
        when(productRepository.existsByCompanyAndBranchWithPositiveStock(CompanyOid.of("company-1"), "b-1"))
                .thenReturn(true);

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> branchService.deleteBranch("b-1", "company-1")
        );

        assertEquals("BRANCH_WITH_STOCK_ERROR", exception.getMessage());
        assertEquals(BranchConstants.BRANCH_WITH_STOCK_ERROR, exception.getMessage());
        assertEquals(List.of(BranchConstants.BRANCH_WITH_STOCK_ERROR), exception.getDetails());
        verify(productRepository).existsByCompanyAndBranchWithPositiveStock(CompanyOid.of("company-1"), "b-1");
        verify(branchRepository, never()).save(any());
        verify(userRepository, never()).findActiveByCompanyAndBranchOid(any(), any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void deleteBranchDeactivatesAssociatedUsersAfterDeletingTheBranch() {
        Branch existing = branch();
        User linkedUser = user("u-1");
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(branchValidator.requireExisting(CompanyOid.of("company-1"), "b-1")).thenReturn(existing);
        when(productRepository.existsByCompanyAndBranchWithPositiveStock(CompanyOid.of("company-1"), "b-1"))
                .thenReturn(false);
        when(userRepository.findActiveByCompanyAndBranchOid(CompanyOid.of("company-1"), "b-1"))
                .thenReturn(List.of(linkedUser));

        branchService.deleteBranch("b-1", "company-1");

        ArgumentCaptor<Branch> branchCaptor = ArgumentCaptor.forClass(Branch.class);
        verify(branchRepository).save(branchCaptor.capture());
        Branch savedBranch = branchCaptor.getValue();
        assertEquals("b-1", savedBranch.getId());
        assertTrue(savedBranch.getIsDelete());
        assertFalse(savedBranch.getIsActive());

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();
        assertEquals("u-1", savedUser.getId());
        assertFalse(savedUser.isActive());
        assertFalse(savedUser.isDelete());
        assertTrue(savedUser.getUpdatedDate().isAfter(linkedUser.getUpdatedDate()));

        InOrder inOrder = inOrder(branchRepository, userRepository);
        inOrder.verify(branchRepository).save(any(Branch.class));
        inOrder.verify(userRepository).findActiveByCompanyAndBranchOid(CompanyOid.of("company-1"), "b-1");
        inOrder.verify(userRepository).save(any(User.class));
    }

    @Test
    void deleteBranchFormatsAUserDeactivationFailure() {
        Branch existing = branch();
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(branchValidator.requireExisting(CompanyOid.of("company-1"), "b-1")).thenReturn(existing);
        when(productRepository.existsByCompanyAndBranchWithPositiveStock(CompanyOid.of("company-1"), "b-1"))
                .thenReturn(false);
        when(userRepository.findActiveByCompanyAndBranchOid(CompanyOid.of("company-1"), "b-1"))
                .thenReturn(List.of(user("u-1")));
        when(userRepository.save(any(User.class))).thenThrow(new RuntimeException("database down"));

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> branchService.deleteBranch("b-1", "company-1")
        );

        assertEquals(List.of(BranchConstants.DELETE_ERROR), exception.getDetails());
    }

    @Test
    void deleteBranchRejectsAMissingBranchWithoutSaving() {
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(branchValidator.requireExisting(CompanyOid.of("company-1"), "b-9"))
                .thenThrow(new InvalidRequestException(
                        com.contatodo.shared.constants.ResponseConstants.VALIDATION_ERROR_MESSAGE,
                        List.of(BranchConstants.NOT_FOUND_ERROR)
                ));

        assertThrows(
                InvalidRequestException.class,
                () -> branchService.deleteBranch("b-9", "company-1")
        );
        verify(branchRepository, never()).save(any());
    }

    @Test
    void deleteBranchFormatsAPersistenceFailure() {
        Branch existing = branch();
        when(companyService.resolveRequiredCompanyOid("company-1")).thenReturn(CompanyOid.of("company-1"));
        when(branchValidator.requireExisting(CompanyOid.of("company-1"), "b-1")).thenReturn(existing);
        when(branchRepository.save(any(Branch.class))).thenThrow(new RuntimeException("database down"));

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> branchService.deleteBranch("b-1", "company-1")
        );

        assertEquals(List.of(BranchConstants.DELETE_ERROR), exception.getDetails());
    }

    private CreateBranchRequest createRequest() {
        CreateBranchRequest request = new CreateBranchRequest();
        request.setName("Downtown");
        request.setUbication("Main street 100");
        request.setPhoneNumber("555-0100");
        request.setCompanyOid("company-1");
        return request;
    }

    private Branch branch() {
        LocalDateTime createdDate = LocalDateTime.of(2024, 1, 1, 10, 0);
        return Branch.builder()
                .id("b-1")
                .name("Downtown")
                .ubication("Main street 100")
                .phoneNumber("555-0100")
                .companyOid("company-1")
                .createdDate(createdDate)
                .updatedDate(createdDate)
                .byUserOid("user-1")
                .isDelete(false)
                .isActive(true)
                .build();
    }

    private User user(String id) {
        LocalDateTime createdDate = LocalDateTime.of(2024, 1, 1, 10, 0);
        return User.builder()
                .id(id)
                .userName("ana")
                .email("ana@example.com")
                .password("secret")
                .name("Ana")
                .roleId("role-1")
                .companyOid("company-1")
                .branchOid("b-1")
                .isActive(true)
                .isDelete(false)
                .createdDate(createdDate)
                .updatedDate(createdDate)
                .build();
    }

    private BranchResponse response() {
        BranchResponse response = new BranchResponse();
        response.setId("b-1");
        response.setName("Downtown");
        response.setUbication("Main street 100");
        response.setPhoneNumber("555-0100");
        response.setCompanyOid("company-1");
        response.setByUserOid("user-1");
        response.setIsDeleted(false);
        response.setIsActive(true);
        return response;
    }
}
