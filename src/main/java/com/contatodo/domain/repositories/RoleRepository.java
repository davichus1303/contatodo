package com.contatodo.domain.repositories;

import com.contatodo.domain.entities.Role;
import com.contatodo.domain.model.CompanyOid;

import java.util.List;
import java.util.Optional;

/**
 * Repository port for roles.
 *
 * <p>Catalog reads are scoped to a company plus the shared legacy roles that
 * carry no {@code companyOid} yet (the {@code Root} role stays global and is
 * resolved by id, never listed). Updating a shared role claims it for that
 * company.</p>
 */
public interface RoleRepository {

    /**
     * Saves a role.
     *
     * @param role Role to save.
     * @return Saved role.
     */
    Role save(Role role);

    /**
     * Finds a role by ID regardless of company.
     *
     * @param id Role ID.
     * @return Optional role.
     */
    Optional<Role> findById(String id);

    /**
     * Finds all non-deleted roles visible to a company: its own roles plus the
     * shared legacy roles, excluding the global {@code Root} role.
     *
     * @param companyOid Owning company identifier.
     * @return List of non-deleted roles ordered by name.
     */
    List<Role> findAllNotDeletedByCompanyOrGlobal(CompanyOid companyOid);

    /**
     * Finds a role by ID within the company visibility scope.
     *
     * @param id Role ID.
     * @param companyOid Owning company identifier.
     * @return Optional role.
     */
    Optional<Role> findByIdAndCompanyOrGlobal(String id, CompanyOid companyOid);

    /**
     * Finds a role by name owned strictly by a company (not shared legacy).
     *
     * @param name Role name.
     * @param companyOid Owning company identifier.
     * @return Optional role.
     */
    Optional<Role> findByNameAndCompany(String name, CompanyOid companyOid);

    /**
     * Finds all non-deleted shared roles without a company, used to seed the
     * default roles of a newly created company.
     *
     * @return List of shared non-deleted roles.
     */
    List<Role> findAllNotDeletedGlobal();
}
