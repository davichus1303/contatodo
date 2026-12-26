package com.contatodo.domain.repositories;

import com.contatodo.domain.entities.AcquisitionType;
import com.contatodo.domain.model.CompanyOid;

import java.util.List;
import java.util.Optional;

/**
 * Repository port for acquisition types.
 *
 * <p>Reads are scoped strictly to the owning {@code companyOid}; types without
 * one are shared legacy records that stay invisible until claimed.</p>
 */
public interface AcquisitionTypeRepository {

    /**
     * Saves an acquisition type.
     *
     * @param acquisitionType Acquisition type to save.
     * @return Saved acquisition type.
     */
    AcquisitionType save(AcquisitionType acquisitionType);

    /**
     * Finds an acquisition type by ID regardless of company.
     *
     * @param id Acquisition type ID.
     * @return Optional acquisition type.
     */
    Optional<AcquisitionType> findById(String id);

    /**
     * Finds all active and non-deleted acquisition types owned by a company.
     *
     * @param companyOid Owning company identifier.
     * @return List of active acquisition types.
     */
    List<AcquisitionType> findActiveAndNotDeletedByCompany(CompanyOid companyOid);

    /**
     * Finds an acquisition type by name owned by a company.
     *
     * @param name Acquisition type name.
     * @param companyOid Owning company identifier.
     * @return Optional acquisition type.
     */
    Optional<AcquisitionType> findByNameAndCompany(String name, CompanyOid companyOid);

    /**
     * Finds an acquisition type by ID within the company visibility scope,
     * including shared legacy types so they can still be claimed on update.
     *
     * @param id Acquisition type ID.
     * @param companyOid Owning company identifier.
     * @return Optional acquisition type.
     */
    Optional<AcquisitionType> findByIdAndCompanyOrGlobal(String id, CompanyOid companyOid);

    /**
     * Finds all non-deleted acquisition types owned by a company (both active
     * and inactive), ordered by name.
     *
     * @param companyOid Owning company identifier.
     * @return List of non-deleted acquisition types ordered by name.
     */
    List<AcquisitionType> findAllNotDeletedByCompany(CompanyOid companyOid);
}
