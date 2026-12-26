package com.contatodo.adapters.outbound.persistence.adapter;

import com.contatodo.adapters.outbound.persistence.document.AcquisitionTypeDocument;
import com.contatodo.adapters.outbound.persistence.mapper.AcquisitionTypePersistenceMapper;
import com.contatodo.adapters.outbound.persistence.repository.AcquisitionTypeMongoRepository;
import com.contatodo.domain.entities.AcquisitionType;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.repositories.AcquisitionTypeRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Adapter implementing the acquisition type repository port.
 *
 * <p>Company-scoped reads match only the owning {@code companyOid}; documents
 * without one are shared legacy types that stay invisible to every company
 * until an update claims them.</p>
 */
@Repository
public class AcquisitionTypeRepositoryAdapter implements AcquisitionTypeRepository {

    private final AcquisitionTypeMongoRepository acquisitionTypeMongoRepository;
    private final AcquisitionTypePersistenceMapper persistenceMapper;
    private final MongoTemplate mongoTemplate;

    /**
     * Creates an acquisition type repository adapter.
     *
     * @param acquisitionTypeMongoRepository Mongo repository.
     * @param persistenceMapper Persistence mapper.
     * @param mongoTemplate Mongo template.
     */
    public AcquisitionTypeRepositoryAdapter(
            AcquisitionTypeMongoRepository acquisitionTypeMongoRepository,
            AcquisitionTypePersistenceMapper persistenceMapper,
            MongoTemplate mongoTemplate
    ) {
        this.acquisitionTypeMongoRepository = acquisitionTypeMongoRepository;
        this.persistenceMapper = persistenceMapper;
        this.mongoTemplate = mongoTemplate;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public AcquisitionType save(AcquisitionType acquisitionType) {
        AcquisitionTypeDocument document = persistenceMapper.toDocument(acquisitionType);
        AcquisitionTypeDocument savedDocument = acquisitionTypeMongoRepository.save(document);
        return persistenceMapper.toEntity(savedDocument);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<AcquisitionType> findById(String id) {
        return acquisitionTypeMongoRepository.findById(id).map(persistenceMapper::toEntity);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<AcquisitionType> findActiveAndNotDeletedByCompany(CompanyOid companyOid) {
        Query query = companyQuery(companyOid);
        query.addCriteria(Criteria.where("isActive").is(true).and("isDeleted").is(false));
        return mongoTemplate.find(query, AcquisitionTypeDocument.class).stream()
                .map(persistenceMapper::toEntity)
                .toList();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<AcquisitionType> findByNameAndCompany(String name, CompanyOid companyOid) {
        Query query = companyQuery(companyOid);
        query.addCriteria(Criteria.where("name").is(name));
        return Optional.ofNullable(mongoTemplate.findOne(query, AcquisitionTypeDocument.class))
                .map(persistenceMapper::toEntity);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<AcquisitionType> findByIdAndCompanyOrGlobal(String id, CompanyOid companyOid) {
        Query query = companyScopeQuery(companyOid);
        query.addCriteria(Criteria.where("_id").is(id));
        return Optional.ofNullable(mongoTemplate.findOne(query, AcquisitionTypeDocument.class))
                .map(persistenceMapper::toEntity);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<AcquisitionType> findAllNotDeletedByCompany(CompanyOid companyOid) {
        Query query = companyQuery(companyOid);
        query.addCriteria(Criteria.where("isDeleted").is(false));
        query.with(Sort.by(Sort.Direction.ASC, "name"));
        return mongoTemplate.find(query, AcquisitionTypeDocument.class).stream()
                .map(persistenceMapper::toEntity)
                .toList();
    }

    /**
     * Builds the strict ownership scope: only documents whose {@code companyOid}
     * equals the given company.
     *
     * @param companyOid Owning company identifier.
     * @return Query restricted to the owning company.
     */
    private Query companyQuery(CompanyOid companyOid) {
        return Query.query(Criteria.where("companyOid").is(companyOid.value()));
    }

    /**
     * Builds the claim scope: the owning company documents plus the shared
     * legacy documents whose {@code companyOid} is absent or null, so an
     * update can still claim them.
     *
     * @param companyOid Owning company identifier.
     * @return Query restricted to the company plus claimable legacy types.
     */
    private Query companyScopeQuery(CompanyOid companyOid) {
        return Query.query(Criteria.where("companyOid").in(companyOid.value(), null));
    }
}
