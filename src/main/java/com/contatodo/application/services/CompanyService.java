package com.contatodo.application.services;

import com.contatodo.application.dto.request.CreateCompaniesRequest;
import com.contatodo.application.dto.request.UpdateCompanyRequest;
import com.contatodo.application.dto.response.CompanyResponse;
import com.contatodo.application.mapper.CompanyMapper;
import com.contatodo.application.port.AuthenticatedUserProvider;
import com.contatodo.application.port.CompanyContextProvider;
import com.contatodo.application.port.ModulePermissionChecker;
import com.contatodo.application.validators.CompanyOidValidator;
import com.contatodo.application.validators.CompanyValidator;
import com.contatodo.domain.entities.Company;
import com.contatodo.domain.entities.Role;
import com.contatodo.domain.entities.User;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.model.ModulePermissionAction;
import com.contatodo.domain.repositories.CompanyRepository;
import com.contatodo.domain.repositories.RoleRepository;
import com.contatodo.domain.repositories.UserRepository;
import com.contatodo.shared.constants.AuthConstants;
import com.contatodo.shared.constants.CompanyConstants;
import com.contatodo.shared.constants.ModuleConstants;
import com.contatodo.shared.exceptions.ResourceNotFoundException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Service containing company business logic.
 */
@Service
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final CompanyMapper companyMapper;
    private final CompanyValidator companyValidator;
    private final AuthenticatedUserProvider authenticatedUserProvider;
    private final CompanyContextProvider companyContextProvider;
    private final CompanyOidValidator companyOidValidator;
    private final RoleRepository roleRepository;
    private final ModulePermissionChecker modulePermissionChecker;

    /**
     * Creates a company service.
     *
     * @param companyRepository Company repository port.
     * @param userRepository User repository port used to resolve the contact data.
     * @param companyMapper Company mapper.
     * @param companyValidator Company validator.
     * @param authenticatedUserProvider Authenticated user provider.
     * @param companyContextProvider Company context provider.
     * @param companyOidValidator Company identifier validator.
     * @param roleRepository Role repository used to seed default roles.
     * @param modulePermissionChecker Module permission checker.
     */
    public CompanyService(
            CompanyRepository companyRepository,
            UserRepository userRepository,
            CompanyMapper companyMapper,
            CompanyValidator companyValidator,
            AuthenticatedUserProvider authenticatedUserProvider,
            CompanyContextProvider companyContextProvider,
            CompanyOidValidator companyOidValidator,
            RoleRepository roleRepository,
            ModulePermissionChecker modulePermissionChecker
    ) {
        this.companyRepository = companyRepository;
        this.userRepository = userRepository;
        this.companyMapper = companyMapper;
        this.companyValidator = companyValidator;
        this.authenticatedUserProvider = authenticatedUserProvider;
        this.companyContextProvider = companyContextProvider;
        this.companyOidValidator = companyOidValidator;
        this.roleRepository = roleRepository;
        this.modulePermissionChecker = modulePermissionChecker;
    }

    /**
     * Creates one or more companies in a single call.
     *
     * <p>The whole batch is validated before anything is persisted, and the
     * authenticated user is recorded as the creator of every company.</p>
     *
     * @param request Create companies request.
     * @return Created company responses with their resolved contact data.
     */
    public List<CompanyResponse> createCompanies(CreateCompaniesRequest request) {
        modulePermissionChecker.requirePermission(ModuleConstants.COMPANIES_LINK, ModulePermissionAction.CREATE);
        companyValidator.validateCreateRequest(request);

        String createdBy = authenticatedUserProvider.getCurrentUserOid();
        List<Company> companies = companyMapper.toEntityList(request.getCompanies(), createdBy);
        List<Company> savedCompanies = companyRepository.saveAll(companies);
        seedDefaultRoles(savedCompanies, createdBy);
        return companyMapper.toResponseList(savedCompanies, resolveContacts(savedCompanies));
    }

    /**
     * Updates a single existing company.
     *
     * <p>The original company is loaded from the database; when it does not
     * exist (or is logically deleted) the process stops with a not found error.
     * Only the fields present in the request are changed.</p>
     *
     * @param id Company identifier.
     * @param request Update company request.
     * @return Updated company response with its resolved contact data.
     */
    public CompanyResponse updateCompany(String id, UpdateCompanyRequest request) {
        modulePermissionChecker.requirePermission(ModuleConstants.COMPANIES_LINK, ModulePermissionAction.UPDATE);
        companyValidator.validateUpdateRequest(request);

        Company company = requireExistingCompany(id);

        Company updatedCompany = companyRepository.save(
                companyMapper.applyUpdate(company, request, authenticatedUserProvider.getCurrentUserOid())
        );
        return companyMapper.toResponse(updatedCompany, resolveContact(updatedCompany.getContactUserOId()));
    }

    /**
     * Performs the logical deletion of a single company.
     *
     * <p>The company is loaded and, when found, persisted again as an updated
     * copy with its delete flag set to true and its active flag set to false.</p>
     *
     * @param id Company identifier.
     */
    public void deleteCompany(String id) {
        modulePermissionChecker.requirePermission(ModuleConstants.COMPANIES_LINK, ModulePermissionAction.DELETE);
        Company company = requireExistingCompany(id);

        companyRepository.save(company.markDeleted());
    }

    /**
     * Retrieves all non-deleted companies, resolving each related contact user.
     *
     * <p>Each contact is looked up at most once. A contact that cannot be
     * resolved (missing identifier, not found or lookup error) is left empty
     * for that company without failing the whole query.</p>
     *
     * @return List of company responses.
     */
    public List<CompanyResponse> getCompanies() {
        modulePermissionChecker.requirePermission(ModuleConstants.COMPANIES_LINK, ModulePermissionAction.VIEW);
        List<Company> companies = companyRepository.findAllNotDeleted();
        return companyMapper.toResponseList(companies, resolveContacts(companies));
    }

    /**
     * Retrieves all active companies that are not deleted, resolving each
     * related contact user.
     *
     * <p>Each contact is looked up at most once. A contact that cannot be
     * resolved (missing identifier, not found or lookup error) is left empty
     * for that company without failing the whole query.</p>
     *
     * @return List of active, non-deleted company responses.
     */
    public List<CompanyResponse> getActiveCompanies() {
        modulePermissionChecker.requirePermission(ModuleConstants.COMPANIES_LINK, ModulePermissionAction.VIEW);
        List<Company> companies = companyRepository.findAllActiveNotDeleted();
        return companyMapper.toResponseList(companies, resolveContacts(companies));
    }

    /**
     * Resolves the owning company of a write operation from the requested value.
     *
     * <p>The company of the session wins. Only when the token carries none is
     * the company identifier supplied in the request used. A record may still
     * be written without a company, so a missing identifier leaves the result
     * {@code null}.</p>
     *
     * @param requestedCompanyOid Optional company identifier supplied in the request.
     * @return Company identifier, or {@code null} when neither source provides one.
     * @throws ResourceNotFoundException when the requested company cannot be used.
     */
    public CompanyOid resolveCompanyOid(String requestedCompanyOid) {
        Optional<CompanyOid> sessionCompany = companyContextProvider.currentCompanyOid();
        if (sessionCompany.isPresent()) {
            return sessionCompany.get();
        }
        if (requestedCompanyOid != null && !requestedCompanyOid.isBlank()) {
            return CompanyOid.of(companyOidValidator.validate(requestedCompanyOid));
        }
        return null;
    }

    /**
     * Resolves the owning company of a write that cannot exist without one.
     *
     * <p>Resolution follows the same precedence as
     * {@link #resolveCompanyOid(String)}: the company of the session wins and
     * only a session without a company falls back to the requested value. The
     * difference is the outcome when neither source provides one. A write whose
     * owning company also scopes the records it reads, such as creating a sale,
     * has nothing coherent to fall back to, so it is rejected instead of being
     * written without a company.</p>
     *
     * @param requestedCompanyOid Optional company identifier supplied in the request.
     * @return Company identifier, never {@code null}.
     * @throws ResourceNotFoundException when neither source provides a company or the requested one cannot be used.
     */
    public CompanyOid resolveRequiredCompanyOid(String requestedCompanyOid) {
        CompanyOid companyOid = resolveCompanyOid(requestedCompanyOid);
        if (companyOid == null) {
            throw new ResourceNotFoundException(AuthConstants.COMPANY_CONTEXT_REQUIRED);
        }
        return companyOid;
    }

    /**
     * Resolves the owning company of a read query from the requested value.
     *
     * <p>The company identifier supplied in the request wins. Only when the
     * request carries none is the company of the session/token used. A read has
     * no separate bucket to fall back to, so a missing, blank or invalid value
     * is rejected.</p>
     *
     * @param requestedCompanyOid Company identifier supplied in the request.
     * @return Company to scope the query to.
     * @throws ResourceNotFoundException when no company can be resolved.
     */
    public CompanyOid resolveReadCompanyOid(String requestedCompanyOid) {
        if (requestedCompanyOid != null && !requestedCompanyOid.isBlank()) {
            return CompanyOid.of(companyOidValidator.validate(requestedCompanyOid));
        }
        Optional<CompanyOid> sessionCompany = companyContextProvider.currentCompanyOid();
        if (sessionCompany.isPresent()) {
            return sessionCompany.get();
        }
        throw new ResourceNotFoundException(AuthConstants.COMPANY_CONTEXT_REQUIRED);
    }

    /**
     * Resolves the company to persist on an update.
     *
     * <p>The session company always wins. Only a session without a company can
     * target the company supplied in the request body, falling back to the
     * source company resolved from the request parameter.</p>
     *
     * @param sourceCompanyOid Company resolved from the request parameter.
     * @param bodyCompanyOid Optional company identifier supplied in the body.
     * @return Company to persist.
     */
    public CompanyOid resolveTargetCompanyOid(CompanyOid sourceCompanyOid, String bodyCompanyOid) {
        if (bodyCompanyOid == null || bodyCompanyOid.isBlank()) {
            return sourceCompanyOid;
        }
        return resolveRequiredCompanyOid(bodyCompanyOid);
    }

    /**
     * Loads a non-deleted company by identifier.
     *
     * @param id Company identifier.
     * @return Persisted company.
     * @throws ResourceNotFoundException when the company does not exist or is deleted.
     */
    private Company requireExistingCompany(String id) {
        return companyRepository.findById(id)
                .filter(existingCompany -> !Boolean.TRUE.equals(existingCompany.getIsDeleted()))
                .orElseThrow(() -> new ResourceNotFoundException(CompanyConstants.COMPANY_NOT_FOUND));
    }

    /**
     * Resolves the contact users referenced by the given companies, keyed by user identifier.
     *
     * @param companies Companies whose contacts must be resolved.
     * @return Map of user identifiers to resolved users.
     */
    private Map<String, User> resolveContacts(List<Company> companies) {
        Map<String, User> contacts = new HashMap<>();
        for (Company company : companies) {
            String contactUserOId = company.getContactUserOId();
            if (contactUserOId == null || contacts.containsKey(contactUserOId)) {
                continue;
            }
            User contact = resolveContact(contactUserOId);
            if (contact != null) {
                contacts.put(contactUserOId, contact);
            }
        }
        return contacts;
    }

    /**
     * Looks up a single contact user, tolerating a missing or failing lookup.
     *
     * @param contactUserOId Contact user identifier.
     * @return Resolved user, or null when it cannot be resolved.
     */
    private User resolveContact(String contactUserOId) {
        if (contactUserOId == null) {
            return null;
        }
        try {
            return userRepository.findById(contactUserOId).orElse(null);
        } catch (RuntimeException exception) {
            // A broken contact must never fail the company operation.
            return null;
        }
    }

    /**
     * Seeds the default roles of each newly created company by cloning the
     * shared legacy roles, excluding the global {@code Root} role. Companies
     * that already own a role with the same name are skipped, so repeated
     * creation does not duplicate them.
     *
     * @param companies Newly persisted companies.
     * @param createdBy Identifier of the user creating the companies.
     */
    private void seedDefaultRoles(List<Company> companies, String createdBy) {
        List<Role> templates = roleRepository.findAllNotDeletedGlobal().stream()
                .filter(role -> !AuthConstants.ROOT_ROLE_NAME.equalsIgnoreCase(role.getName()))
                .toList();
        if (templates.isEmpty()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        for (Company company : companies) {
            CompanyOid companyOid = CompanyOid.of(company.getId());
            for (Role template : templates) {
                if (roleRepository.findByNameAndCompany(template.getName(), companyOid).isPresent()) {
                    continue;
                }
                roleRepository.save(Role.builder()
                        .name(template.getName())
                        .permissions(template.getPermissions())
                        .isActive(template.getIsActive())
                        .isDeleted(false)
                        .createdDate(now)
                        .updatedDate(now)
                        .byUserOid(createdBy)
                        .companyOid(companyOid)
                        .build());
            }
        }
    }
}
