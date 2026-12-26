package com.contatodo.adapters.outbound.persistence.adapter;

import com.contatodo.adapters.outbound.persistence.document.PaymentMethodDocument;
import com.contatodo.adapters.outbound.persistence.mapper.PaymentMethodPersistenceMapper;
import com.contatodo.adapters.outbound.persistence.repository.PaymentMethodMongoRepository;
import com.contatodo.domain.entities.PaymentMethod;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.repositories.PaymentMethodRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Adapter implementing the payment method repository port.
 */
@Repository
public class PaymentMethodRepositoryAdapter implements PaymentMethodRepository {

    private final PaymentMethodMongoRepository paymentMethodMongoRepository;
    private final PaymentMethodPersistenceMapper persistenceMapper;

    /**
     * Creates a payment method repository adapter.
     *
     * @param paymentMethodMongoRepository Mongo repository.
     * @param persistenceMapper Persistence mapper.
     */
    public PaymentMethodRepositoryAdapter(
            PaymentMethodMongoRepository paymentMethodMongoRepository,
            PaymentMethodPersistenceMapper persistenceMapper
    ) {
        this.paymentMethodMongoRepository = paymentMethodMongoRepository;
        this.persistenceMapper = persistenceMapper;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PaymentMethod save(PaymentMethod paymentMethod) {
        PaymentMethodDocument document = persistenceMapper.toDocument(paymentMethod);
        PaymentMethodDocument savedDocument = paymentMethodMongoRepository.save(document);
        return persistenceMapper.toEntity(savedDocument);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<PaymentMethod> findAllNotDeletedByCompany(CompanyOid companyOid) {
        String companyValue = companyOid != null ? companyOid.value() : null;
        return persistenceMapper.toEntityList(
                paymentMethodMongoRepository.findByIsDeleteFalseAndCompanyOidOrderByNameAsc(companyValue)
        );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<PaymentMethod> findActiveNotDeletedByCompany(CompanyOid companyOid) {
        String companyValue = companyOid != null ? companyOid.value() : null;
        return persistenceMapper.toEntityList(
                paymentMethodMongoRepository.findByIsActiveTrueAndIsDeleteFalseAndCompanyOidOrderByNameAsc(companyValue)
        );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<PaymentMethod> findNotDeletedByCompanyAndOid(CompanyOid companyOid, String paymentMethodOid) {
        String companyValue = companyOid != null ? companyOid.value() : null;
        return paymentMethodMongoRepository.findByIsDeleteFalseAndCompanyOidAndId(companyValue, paymentMethodOid)
                .map(persistenceMapper::toEntity);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<PaymentMethod> findNotDeletedById(String paymentMethodOid) {
        return paymentMethodMongoRepository.findByIsDeleteFalseAndId(paymentMethodOid)
                .map(persistenceMapper::toEntity);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<PaymentMethod> findNotDeletedByCompanyAndName(CompanyOid companyOid, String name) {
        String companyValue = companyOid != null ? companyOid.value() : null;
        return paymentMethodMongoRepository.findByIsDeleteFalseAndCompanyOidAndName(companyValue, name)
                .map(persistenceMapper::toEntity);
    }
}
