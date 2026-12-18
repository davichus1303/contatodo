package com.contatodo.adapters.outbound.persistence.repository;

import com.contatodo.adapters.outbound.persistence.document.BranchDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data MongoDB repository for branches.
 *
 * <p>The non-deleted and company filters are part of the derived query so
 * MongoDB returns only the matching documents.</p>
 */
public interface BranchMongoRepository extends MongoRepository<BranchDocument, String> {

    /**
     * Finds every non-deleted branch of the given company ordered by name.
     *
     * @param companyOid Owning company identifier.
     * @return List of non-deleted branch documents.
     */
    List<BranchDocument> findByIsDeleteFalseAndCompanyOidOrderByNameAsc(String companyOid);

    /**
     * Finds every active, non-deleted branch of the given company ordered by name.
     *
     * @param companyOid Owning company identifier.
     * @return List of active branch documents.
     */
    List<BranchDocument> findByIsActiveTrueAndIsDeleteFalseAndCompanyOidOrderByNameAsc(String companyOid);

    /**
     * Finds a non-deleted branch of the given company.
     *
     * @param companyOid Owning company identifier.
     * @param id Branch identifier.
     * @return Optional matching branch document.
     */
    Optional<BranchDocument> findByIsDeleteFalseAndCompanyOidAndId(String companyOid, String id);

    /**
     * Finds a non-deleted branch by identifier, regardless of its company.
     *
     * @param id Branch identifier.
     * @return Optional matching branch document.
     */
    Optional<BranchDocument> findByIsDeleteFalseAndId(String id);

    /**
     * Finds the non-deleted branch with the given name for the given company.
     *
     * @param companyOid Owning company identifier.
     * @param name Branch name.
     * @return Optional matching branch document.
     */
    Optional<BranchDocument> findByIsDeleteFalseAndCompanyOidAndName(String companyOid, String name);
}
