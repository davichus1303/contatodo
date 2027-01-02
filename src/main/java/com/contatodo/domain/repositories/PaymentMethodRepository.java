package com.contatodo.domain.repositories;

import com.contatodo.domain.entities.PaymentMethod;
import com.contatodo.domain.model.CompanyOid;

import java.util.List;
import java.util.Optional;

/**
 * Repository port for payment methods.
 */
public interface PaymentMethodRepository {

    /**
     * Saves a payment method.
     *
     * @param paymentMethod Payment method to save.
     * @return Saved payment method.
     */
    PaymentMethod save(PaymentMethod paymentMethod);

    /**
     * Finds every non-deleted payment method owned by the given company, regardless of
     * its active flag.
     *
     * @param companyOid Owning company.
     * @return List of non-deleted payment methods ordered by name.
     */
    List<PaymentMethod> findAllNotDeletedByCompany(CompanyOid companyOid);

    /**
     * Finds every active and non-deleted payment method owned by the given company.
     *
     * @param companyOid Owning company.
     * @return List of active, non-deleted payment methods ordered by name.
     */
    List<PaymentMethod> findActiveNotDeletedByCompany(CompanyOid companyOid);

    /**
     * Finds the non-deleted payment method with the given identifier inside the given
     * company, regardless of its active flag.
     *
     * @param companyOid Owning company.
     * @param paymentMethodOid Payment method identifier.
     * @return Optional matching payment method, empty when it does not exist.
     */
    Optional<PaymentMethod> findNotDeletedByCompanyAndOid(CompanyOid companyOid, String paymentMethodOid);

    /**
     * Finds the non-deleted payment method with the given identifier, regardless of its
     * company.
     *
     * @param paymentMethodOid Payment method identifier.
     * @return Optional matching payment method, empty when it does not exist.
     */
    Optional<PaymentMethod> findNotDeletedById(String paymentMethodOid);

    /**
     * Finds the non-deleted payment method with the given name inside the given
     * company, regardless of its active flag.
     *
     * @param companyOid Owning company.
     * @param name Payment method name.
     * @return Optional matching payment method, empty when it does not exist.
     */
    Optional<PaymentMethod> findNotDeletedByCompanyAndName(CompanyOid companyOid, String name);
}
