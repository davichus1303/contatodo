package com.contatodo.adapters.outbound.persistence.adapter;

import com.contatodo.adapters.outbound.persistence.SalePersistenceConstants;
import com.contatodo.adapters.outbound.persistence.document.SaleDocument;
import com.contatodo.adapters.outbound.persistence.document.SaleNumberSequenceDocument;
import com.contatodo.adapters.outbound.persistence.mapper.SalePersistenceMapper;
import com.contatodo.adapters.outbound.persistence.repository.SaleMongoRepository;
import com.contatodo.domain.entities.Sale;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.model.SaleBranchFilter;
import com.contatodo.domain.repositories.SaleRepository;
import com.contatodo.shared.constants.SaleConstants;
import com.contatodo.shared.utils.DateUtils;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Adapter implementing the sale repository port on top of MongoDB.
 *
 * <p>All reads are company-scoped; the owning company is resolved by the
 * application layer and passed into each query.</p>
 */
@Repository
public class SaleRepositoryAdapter implements SaleRepository {

    private final SaleMongoRepository saleMongoRepository;
    private final SalePersistenceMapper persistenceMapper;
    private final MongoTemplate mongoTemplate;

    /**
     * Creates a sale repository adapter.
     *
     * @param saleMongoRepository Mongo repository.
     * @param persistenceMapper Persistence mapper.
     * @param mongoTemplate Mongo template.
     */
    public SaleRepositoryAdapter(
            SaleMongoRepository saleMongoRepository,
            SalePersistenceMapper persistenceMapper,
            MongoTemplate mongoTemplate
    ) {
        this.saleMongoRepository = saleMongoRepository;
        this.persistenceMapper = persistenceMapper;
        this.mongoTemplate = mongoTemplate;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Sale save(Sale sale) {
        SaleDocument document = persistenceMapper.toDocument(sale);
        SaleDocument savedDocument = saleMongoRepository.save(document);
        return persistenceMapper.toEntity(savedDocument);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public long nextSaleNumber(CompanyOid companyOid) {
        Query sequenceQuery = Query.query(Criteria.where(SalePersistenceConstants.ID_FIELD)
                .is(sequenceId(companyOid)));
        if (!mongoTemplate.exists(sequenceQuery, SaleNumberSequenceDocument.COLLECTION_NAME)) {
            seedSequenceFromHighestSaleNumber(sequenceQuery, companyOid);
        }
        Update update = new Update().inc(SalePersistenceConstants.SEQUENCE_VALUE_FIELD, 1);
        FindAndModifyOptions options = FindAndModifyOptions.options().upsert(true).returnNew(true);

        SaleNumberSequenceDocument sequence = mongoTemplate.findAndModify(
                sequenceQuery,
                update,
                options,
                SaleNumberSequenceDocument.class,
                SaleNumberSequenceDocument.COLLECTION_NAME
        );
        if (sequence == null) {
            throw new IllegalStateException(SaleConstants.SALE_NUMBER_SEQUENCE_UNAVAILABLE);
        }
        return sequence.getValue();
    }

    /**
     * Initializes the global counter with the highest sale number already
     * stored, so numbering continues ascending over existing sales.
     *
     * <p>The value is written with {@code $setOnInsert}, so a concurrent seed
     * or increment can never be overwritten.</p>
     *
     * @param sequenceQuery Query matching the counter document.
     * @param companyOid Owning company whose highest sale number seeds the counter.
     */
    private void seedSequenceFromHighestSaleNumber(Query sequenceQuery, CompanyOid companyOid) {
        Query highestQuery = Query.query(Criteria.where(SalePersistenceConstants.COMPANY_OID_FIELD)
                        .is(companyOid != null ? companyOid.value() : null))
                .with(Sort.by(Sort.Direction.DESC, SalePersistenceConstants.SALE_NUMBER_FIELD))
                .limit(1);
        SaleDocument highest = mongoTemplate.findOne(highestQuery, SaleDocument.class);
        long seed = highest != null && highest.getSaleNumber() != null ? highest.getSaleNumber() : 0L;
        mongoTemplate.upsert(
                sequenceQuery,
                new Update().setOnInsert(SalePersistenceConstants.SEQUENCE_VALUE_FIELD, seed),
                SaleNumberSequenceDocument.class,
                SaleNumberSequenceDocument.COLLECTION_NAME
        );
    }

    /**
     * Builds the per-company counter identifier.
     *
     * @param companyOid Owning company, {@code null} keeps sales without a company.
     * @return Stable counter identifier.
     */
    private String sequenceId(CompanyOid companyOid) {
        return SalePersistenceConstants.SALE_NUMBER_SEQUENCE_ID + "|"
                + (companyOid != null ? companyOid.value() : "");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Sale> findBySaleDate(CompanyOid companyOid, LocalDate date, SaleBranchFilter branchFilter) {
        LocalDateTime startOfDay = DateUtils.startOfDay(date);
        LocalDateTime endOfDay = DateUtils.endOfDay(date);
        return findBySaleDateBetween(companyOid, startOfDay, endOfDay, branchFilter);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Sale> findBySaleDateBetween(
            CompanyOid companyOid,
            LocalDateTime startOfDay,
            LocalDateTime endOfDay,
            SaleBranchFilter branchFilter
    ) {
        Query query = scopedQuery(companyOid, branchFilter);
        query.addCriteria(Criteria.where(SalePersistenceConstants.SALE_DATE_FIELD)
                .gte(startOfDay).lte(endOfDay));
        return toEntityList(query);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Sale> findCursorPageBySaleDateBetween(
            CompanyOid companyOid,
            LocalDateTime startOfDay,
            LocalDateTime endOfDay,
            SaleBranchFilter branchFilter,
            String productName,
            String sortBy,
            boolean ascending,
            Double cursorTotal,
            LocalDateTime cursorDate,
            String cursorId,
            int limit,
            boolean forward
    ) {
        Query query = scopedQuery(companyOid, branchFilter);
        query.addCriteria(Criteria.where(SalePersistenceConstants.SALE_DATE_FIELD)
                .gte(startOfDay).lte(endOfDay));

        String sortField = toSortField(sortBy);
        Criteria nameCriteria = nameCriteria(productName);
        Criteria cursorCriteria = cursorId != null
                ? keysetCriteria(sortField, ascending, cursorTotal, cursorDate, cursorId, forward)
                : null;

        List<Criteria> combined = new ArrayList<>();
        if (nameCriteria != null) {
            combined.add(nameCriteria);
        }
        if (cursorCriteria != null) {
            combined.add(cursorCriteria);
        }
        if (!combined.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(combined.toArray(new Criteria[0])));
        }

        Sort.Direction displayDirection = ascending ? Sort.Direction.ASC : Sort.Direction.DESC;
        Sort.Direction queryDirection = forward ? displayDirection : reverse(displayDirection);
        query.with(Sort.by(queryDirection, sortField)
                .and(Sort.by(queryDirection, SalePersistenceConstants.ID_FIELD)));
        query.limit(limit);
        return toEntityList(query);
    }

    /**
     * Builds the optional product name filter.
     *
     * @param productName Product name fragment supplied by the caller.
     * @return Name criteria, or null when the filter is blank.
     */
    private Criteria nameCriteria(String productName) {
        String normalizedName = productName != null ? productName.trim() : "";
        if (normalizedName.isEmpty()) {
            return null;
        }
        String quotedName = Pattern.quote(normalizedName);
        return new Criteria().orOperator(
                Criteria.where(SalePersistenceConstants.PRODUCTS_PRODUCT_NAME_FIELD)
                        .regex(quotedName, SalePersistenceConstants.REGEX_CASE_INSENSITIVE),
                Criteria.where(SalePersistenceConstants.PRODUCT_NAME_FIELD)
                        .regex(quotedName, SalePersistenceConstants.REGEX_CASE_INSENSITIVE)
        );
    }

    /**
     * Builds the keyset boundary for the configured sort field and identifier.
     *
     * @param sortField Document field used for sorting.
     * @param ascending Whether the display order is ascending.
     * @param cursorTotal Total sale price of the boundary item, used when sorting by total.
     * @param cursorDate Sale date of the boundary item, used when sorting by date.
     * @param cursorId Identifier of the boundary item.
     * @param forward True to move after the cursor, false to move before it.
     * @return Criteria excluding every item already shown, or null when the cursor has no value.
     */
    private Criteria keysetCriteria(
            String sortField,
            boolean ascending,
            Double cursorTotal,
            LocalDateTime cursorDate,
            String cursorId,
            boolean forward
    ) {
        Object value = SalePersistenceConstants.TOTAL_SALE_PRICE_FIELD.equals(sortField)
                ? cursorTotal
                : cursorDate;
        if (value == null) {
            return null;
        }
        Object id = mongoId(cursorId);
        boolean greater = ascending == forward;
        Criteria valueRange = greater
                ? Criteria.where(sortField).gt(value)
                : Criteria.where(sortField).lt(value);
        Criteria idRange = greater
                ? Criteria.where(SalePersistenceConstants.ID_FIELD).gt(id)
                : Criteria.where(SalePersistenceConstants.ID_FIELD).lt(id);
        return new Criteria().orOperator(
                valueRange,
                new Criteria().andOperator(Criteria.where(sortField).is(value), idRange)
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
     * Maps a whitelisted sort field to its document field.
     *
     * @param sortBy Sort field supplied by the caller.
     * @return Document field used for sorting.
     */
    private String toSortField(String sortBy) {
        return switch (sortBy) {
            case SaleConstants.SALES_HISTORY_SORT_TOTAL -> SalePersistenceConstants.TOTAL_SALE_PRICE_FIELD;
            default -> SalePersistenceConstants.SALE_DATE_FIELD;
        };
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

    private List<Sale> toEntityList(Query query) {
        return mongoTemplate.find(query, SaleDocument.class).stream()
                .map(persistenceMapper::toEntity)
                .toList();
    }

    /**
     * Builds the company filter for a query.
     *
     * <p>Records without a company are matched by {@code null}, so the write
     * path can still count the next sale number for a company-less sale.</p>
     *
     * @param companyOid Owning company, {@code null} keeps sales without a company.
     * @return Query scoped to the given company.
     */
    private Query companyQuery(CompanyOid companyOid) {
        return Query.query(Criteria.where(SalePersistenceConstants.COMPANY_OID_FIELD)
                .is(companyOid != null ? companyOid.value() : null));
    }

    /**
     * Builds the company filter plus the branch scope criteria.
     *
     * <p>{@code BRANCH} matches only sales stamped with that branch (legacy
     * sales stay out). {@code WITHOUT_BRANCH} matches sales with {@code branchOid}
     * null or absent (Mongo {@code {branchOid: null}} matches both). {@code ALL}
     * leaves the query scoped by company alone.</p>
     *
     * @param companyOid Owning company.
     * @param branchFilter Branch scope, may be null (treated as all branches).
     * @return Query scoped to the given company and branch scope.
     */
    private Query scopedQuery(CompanyOid companyOid, SaleBranchFilter branchFilter) {
        Query query = companyQuery(companyOid);
        Criteria branchCriteria = branchCriteria(branchFilter);
        if (branchCriteria != null) {
            query.addCriteria(branchCriteria);
        }
        return query;
    }

    /**
     * Builds the branch criteria for the given scope.
     *
     * @param branchFilter Branch scope, may be null.
     * @return Branch criteria, or null when no branch restriction applies.
     */
    private Criteria branchCriteria(SaleBranchFilter branchFilter) {
        SaleBranchFilter filter = branchFilter != null ? branchFilter : SaleBranchFilter.all();
        return switch (filter.kind()) {
            case BRANCH -> Criteria.where(SalePersistenceConstants.BRANCH_OID_FIELD).is(filter.branchOid());
            case WITHOUT_BRANCH -> Criteria.where(SalePersistenceConstants.BRANCH_OID_FIELD).is(null);
            case ALL -> null;
        };
    }
}
