package com.contatodo.adapters.outbound.persistence.adapter;

import com.contatodo.adapters.outbound.persistence.document.ProductTransferDocument;
import com.contatodo.adapters.outbound.persistence.mapper.ProductTransferPersistenceMapper;
import com.contatodo.adapters.outbound.persistence.repository.ProductTransferMongoRepository;
import com.contatodo.domain.entities.ProductTransfer;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.repositories.ProductTransferRepository;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Adapter implementing the product transfer repository port on top of MongoDB.
 *
 * <p>All reads are company-scoped and exclude deleted transfers; the owning
 * company is resolved by the application layer and passed into each query.</p>
 */
@Repository
public class ProductTransferRepositoryAdapter implements ProductTransferRepository {

    private final ProductTransferMongoRepository productTransferMongoRepository;
    private final ProductTransferPersistenceMapper persistenceMapper;
    private final MongoTemplate mongoTemplate;

    /**
     * Creates a product transfer repository adapter.
     *
     * @param productTransferMongoRepository Mongo repository.
     * @param persistenceMapper Persistence mapper.
     * @param mongoTemplate Mongo template.
     */
    public ProductTransferRepositoryAdapter(
            ProductTransferMongoRepository productTransferMongoRepository,
            ProductTransferPersistenceMapper persistenceMapper,
            MongoTemplate mongoTemplate
    ) {
        this.productTransferMongoRepository = productTransferMongoRepository;
        this.persistenceMapper = persistenceMapper;
        this.mongoTemplate = mongoTemplate;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ProductTransfer save(ProductTransfer productTransfer) {
        ProductTransferDocument document = persistenceMapper.toDocument(productTransfer);
        ProductTransferDocument savedDocument = productTransferMongoRepository.save(document);
        return persistenceMapper.toEntity(savedDocument);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<ProductTransfer> findNotDeletedByIdAndCompany(CompanyOid companyOid, String id) {
        Query query = notDeletedQuery(companyOid);
        query.addCriteria(Criteria.where("_id").is(id));
        ProductTransferDocument document = mongoTemplate.findOne(query, ProductTransferDocument.class);
        return document != null ? Optional.of(persistenceMapper.toEntity(document)) : Optional.empty();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ProductTransfer> findCursorPageNotDeleted(
            CompanyOid companyOid,
            LocalDateTime startDate,
            LocalDateTime endDate,
            boolean ascending,
            LocalDateTime cursorDate,
            String cursorId,
            int limit,
            boolean forward
    ) {
        // The company filter, keyset boundary and date-range filter are all
        // joined in one andOperator. Adding a second null-key criteria to a
        // Query is rejected by Spring Data MongoDB, so every filter is passed
        // as an operand of the same composite criteria.
        List<Criteria> filters = new ArrayList<>();
        filters.add(companyCriteria(companyOid));
        filters.add(Criteria.where("isDeleted").ne(true));
        filters.add(Criteria.where("createdDate").gte(startDate).lte(endDate));
        if (cursorDate != null && cursorId != null) {
            filters.add(keysetCriteria(ascending, cursorDate, cursorId, forward));
        }
        Query query = Query.query(new Criteria().andOperator(filters));

        Sort.Direction displayDirection = ascending ? Sort.Direction.ASC : Sort.Direction.DESC;
        Sort.Direction queryDirection = forward ? displayDirection : reverse(displayDirection);
        query.with(Sort.by(queryDirection, "createdDate").and(Sort.by(queryDirection, "_id")));
        query.limit(limit);
        return mongoTemplate.find(query, ProductTransferDocument.class).stream()
                .map(persistenceMapper::toEntity)
                .toList();
    }

    /**
     * Builds the keyset boundary on the creation date and identifier.
     *
     * @param ascending Whether the display order is ascending.
     * @param cursorDate Creation date of the boundary item.
     * @param cursorId Identifier of the boundary item.
     * @param forward True to move after the cursor, false to move before it.
     * @return Criteria excluding every item already shown.
     */
    private Criteria keysetCriteria(
            boolean ascending,
            LocalDateTime cursorDate,
            String cursorId,
            boolean forward
    ) {
        Object id = mongoId(cursorId);
        boolean greater = ascending == forward;
        Criteria dateRange = greater
                ? Criteria.where("createdDate").gt(cursorDate)
                : Criteria.where("createdDate").lt(cursorDate);
        Criteria idRange = greater
                ? Criteria.where("_id").gt(id)
                : Criteria.where("_id").lt(id);
        return new Criteria().orOperator(
                dateRange,
                new Criteria().andOperator(Criteria.where("createdDate").is(cursorDate), idRange)
        );
    }

    /**
     * Reverses a sort direction.
     *
     * @param direction Direction to reverse.
     * @return Opposite direction.
     */
    private Sort.Direction reverse(Sort.Direction direction) {
        return direction == Sort.Direction.ASC ? Sort.Direction.DESC : Sort.Direction.ASC;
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
     * Builds the company filter for non-deleted transfers.
     *
     * <p>Records without a company are matched by {@code null}, mirroring the
     * write path of the other modules.</p>
     *
     * @param companyOid Owning company, {@code null} keeps transfers without a company.
     * @return Query scoped to the given company.
     */
    private Query notDeletedQuery(CompanyOid companyOid) {
        return Query.query(notDeletedCriteria(companyOid));
    }

    /**
     * Builds the company and non-deleted filter as a single composite criteria.
     *
     * @param companyOid Owning company, {@code null} keeps transfers without a company.
     * @return Composite criteria shared by every transfer read.
     */
    private Criteria notDeletedCriteria(CompanyOid companyOid) {
        return new Criteria().andOperator(
                companyCriteria(companyOid),
                Criteria.where("isDeleted").ne(true)
        );
    }

    /**
     * Builds the company-only filter shared by every transfer read.
     *
     * @param companyOid Owning company, {@code null} keeps transfers without a company.
     * @return Criteria scoped to the given company.
     */
    private Criteria companyCriteria(CompanyOid companyOid) {
        return Criteria.where("companyOid").is(companyOid != null ? companyOid.value() : null);
    }
}
