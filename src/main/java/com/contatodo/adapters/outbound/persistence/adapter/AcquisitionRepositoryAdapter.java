package com.contatodo.adapters.outbound.persistence.adapter;

import com.contatodo.adapters.outbound.persistence.document.AcquisitionDocument;
import com.contatodo.adapters.outbound.persistence.mapper.AcquisitionPersistenceMapper;
import com.contatodo.adapters.outbound.persistence.repository.AcquisitionMongoRepository;
import com.contatodo.application.port.CompanyContextProvider;
import com.contatodo.shared.constants.AuthConstants;
import com.contatodo.shared.exceptions.ResourceNotFoundException;
import com.contatodo.domain.entities.Acquisition;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.repositories.AcquisitionRepository;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Adapter implementing the acquisition repository port.
 *
 * <p>All reads are company-scoped through {@link #buildBaseQuery()}, which
 * combines the existing filters with the current user's company context.</p>
 */
@Repository
public class AcquisitionRepositoryAdapter implements AcquisitionRepository {

    private final AcquisitionMongoRepository acquisitionMongoRepository;
    private final AcquisitionPersistenceMapper persistenceMapper;
    private final MongoTemplate mongoTemplate;
    private final CompanyContextProvider companyContextProvider;

    /**
     * Creates an acquisition repository adapter.
     *
     * @param acquisitionMongoRepository Mongo repository.
     * @param persistenceMapper Persistence mapper.
     * @param mongoTemplate Mongo template.
     * @param companyContextProvider Company context provider.
     */
    public AcquisitionRepositoryAdapter(
            AcquisitionMongoRepository acquisitionMongoRepository,
            AcquisitionPersistenceMapper persistenceMapper,
            MongoTemplate mongoTemplate,
            CompanyContextProvider companyContextProvider
    ) {
        this.acquisitionMongoRepository = acquisitionMongoRepository;
        this.persistenceMapper = persistenceMapper;
        this.mongoTemplate = mongoTemplate;
        this.companyContextProvider = companyContextProvider;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Acquisition save(Acquisition acquisition) {
        AcquisitionDocument document = persistenceMapper.toDocument(acquisition);
        AcquisitionDocument savedDocument = acquisitionMongoRepository.save(document);
        return persistenceMapper.toEntity(savedDocument);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Acquisition> findByAcquisitionDateBetween(CompanyOid companyOid, LocalDateTime startDate, LocalDateTime endDate) {
        Query query = companyQuery(companyOid);
        query.addCriteria(Criteria.where("acquisitionDate").gte(startDate).lte(endDate)
                .and("isDeleted").is(false));
        return toEntityList(query);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Acquisition> findCursorPageByAcquisitionDateBetween(
            CompanyOid companyOid,
            LocalDateTime startDate,
            LocalDateTime endDate,
            LocalDateTime cursorDate,
            String cursorId,
            int limit,
            boolean forward
    ) {
        Query query = companyQuery(companyOid);
        query.addCriteria(Criteria.where("acquisitionDate").gte(startDate).lte(endDate)
                .and("isDeleted").is(false));

        if (cursorDate != null && cursorId != null) {
            query.addCriteria(dateTieBreaker(cursorDate, cursorId, forward));
        }

        Sort.Direction direction = forward ? Sort.Direction.DESC : Sort.Direction.ASC;
        query.with(Sort.by(direction, "acquisitionDate").and(Sort.by(direction, "_id")));
        query.limit(limit);
        return toEntityList(query);
    }

    /**
     * Builds the keyset boundary for the acquisition date and identifier.
     *
     * @param cursorDate Date of the boundary item.
     * @param cursorId Identifier of the boundary item.
     * @param forward True to move after the cursor, false to move before it.
     * @return Criteria excluding every item already shown.
     */
    private Criteria dateTieBreaker(LocalDateTime cursorDate, String cursorId, boolean forward) {
        Object id = mongoId(cursorId);
        if (forward) {
            return new Criteria().orOperator(
                    Criteria.where("acquisitionDate").lt(cursorDate),
                    new Criteria().andOperator(
                            Criteria.where("acquisitionDate").is(cursorDate),
                            Criteria.where("_id").lt(id)
                    )
            );
        }
        return new Criteria().orOperator(
                Criteria.where("acquisitionDate").gt(cursorDate),
                new Criteria().andOperator(
                        Criteria.where("acquisitionDate").is(cursorDate),
                        Criteria.where("_id").gt(id)
                )
        );
    }

    /**
     * Converts a string identifier into the value stored in {@code _id}.
     *
     * @param id Identifier carried by the cursor.
     * @return Object identifier when the value is a valid ObjectId, the raw string otherwise.
     */
    private Object mongoId(String id) {
        try {
            return new ObjectId(id);
        } catch (IllegalArgumentException exception) {
            return id;
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Acquisition> findByProductOid(String productOid) {
        Query query = buildBaseQuery();
        query.addCriteria(Criteria.where("productOid").is(productOid).and("isDeleted").is(false));
        return toEntityList(query);
    }

    private Query companyQuery(CompanyOid companyOid) {
        return Query.query(Criteria.where("companyOid").is(companyOid != null ? companyOid.value() : null));
    }

    private List<Acquisition> toEntityList(Query query) {
        return mongoTemplate.find(query, AcquisitionDocument.class).stream()
                .map(persistenceMapper::toEntity)
                .toList();
    }

    /**
     * Builds the base query applying the current company filter.
     *
     * <p>Root users (no {@code companyOid} claim) are not filtered. An
     * authenticated company user must resolve its company or the query is
     * rejected. When there is no security context (internal or test flows)
     * the query is returned unfiltered so they keep working.</p>
     *
     * @return Base query with the company filter when applicable.
     */
    private Query buildBaseQuery() {
        if (companyContextProvider.isRoot()) {
            return new Query();
        }
        return companyContextProvider.currentCompanyOid()
                .map(companyOid -> Query.query(Criteria.where("companyOid").is(companyOid.value())))
                .orElseGet(() -> {
                    if (companyContextProvider.isAuthenticated()) {
                        throw new ResourceNotFoundException(AuthConstants.COMPANY_CONTEXT_REQUIRED);
                    }
                    return new Query();
                });
    }
}