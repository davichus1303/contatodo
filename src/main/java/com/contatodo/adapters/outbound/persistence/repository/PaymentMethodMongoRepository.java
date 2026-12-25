package com.contatodo.adapters.outbound.persistence.repository;

import com.contatodo.adapters.outbound.persistence.document.PaymentMethodDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data MongoDB repository for payment methods.
 *
 * <p>The non-deleted and company filters are part of the derived query so
 * MongoDB returns only the matching documents.</p>
 */
public interface PaymentMethodMongoRepository extends MongoRepository<PaymentMethodDocument, String> {

    /**
     * Finds every non-deleted payment method of the given company ordered by name.
     *
     * @param companyOid Owning company identifier.
     * @return List of non-deleted payment method documents.
     */
    List<PaymentMethodDocument> findByIsDeleteFalseAndCompanyOidOrderByNameAsc(String companyOid);

    /**
     * Finds every active and non-deleted payment method of the given company ordered by name.
     *
     * @param companyOid Owning company identifier.
     * @return List of active, non-deleted payment method documents.
     */
    List<PaymentMethodDocument> findByIsActiveTrueAndIsDeleteFalseAndCompanyOidOrderByNameAsc(String companyOid);

    /**
     * Finds a non-deleted payment method of the given company.
     *
     * @param companyOid Owning company identifier.
     * @param id Payment method identifier.
     * @return Optional matching payment method document.
     */
    Optional<PaymentMethodDocument> findByIsDeleteFalseAndCompanyOidAndId(String companyOid, String id);

    /**
     * Finds a non-deleted payment method by identifier, regardless of its company.
     *
     * @param id Payment method identifier.
     * @return Optional matching payment method document.
     */
    Optional<PaymentMethodDocument> findByIsDeleteFalseAndId(String id);

    /**
     * Finds the non-deleted payment method with the given name for the given company.
     *
     * @param companyOid Owning company identifier.
     * @param name Payment method name.
     * @return Optional matching payment method document.
     */
    Optional<PaymentMethodDocument> findByIsDeleteFalseAndCompanyOidAndName(String companyOid, String name);
}
