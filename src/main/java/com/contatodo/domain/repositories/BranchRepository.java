package com.contatodo.domain.repositories;

import com.contatodo.domain.entities.Branch;
import com.contatodo.domain.model.CompanyOid;

import java.util.List;
import java.util.Optional;

/**
 * Repository port for branches.
 */
public interface BranchRepository {

    /**
     * Saves a branch.
     *
     * @param branch Branch to save.
     * @return Saved branch.
     */
    Branch save(Branch branch);

    /**
     * Finds every non-deleted branch owned by the given company, regardless of
     * its active flag.
     *
     * @param companyOid Owning company.
     * @return List of non-deleted branches ordered by name.
     */
    List<Branch> findAllNotDeletedByCompany(CompanyOid companyOid);

    /**
     * Finds every active, non-deleted branch owned by the given company.
     *
     * @param companyOid Owning company.
     * @return List of active branches ordered by name.
     */
    List<Branch> findActiveByCompany(CompanyOid companyOid);

    /**
     * Finds the non-deleted branch with the given identifier inside the given
     * company, regardless of its active flag.
     *
     * @param companyOid Owning company.
     * @param branchOid Branch identifier.
     * @return Optional matching branch, empty when it does not exist.
     */
    Optional<Branch> findNotDeletedByCompanyAndOid(CompanyOid companyOid, String branchOid);

    /**
     * Finds the non-deleted branch with the given identifier, regardless of its
     * company.
     *
     * @param branchOid Branch identifier.
     * @return Optional matching branch, empty when it does not exist.
     */
    Optional<Branch> findNotDeletedById(String branchOid);

    /**
     * Finds the non-deleted branch with the given name inside the given
     * company, regardless of its active flag.
     *
     * @param companyOid Owning company.
     * @param name Branch name.
     * @return Optional matching branch, empty when it does not exist.
     */
    Optional<Branch> findNotDeletedByCompanyAndName(CompanyOid companyOid, String name);
}
