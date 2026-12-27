package com.contatodo.adapters.outbound.persistence.adapter;

import com.contatodo.adapters.outbound.persistence.document.ProductDocument;
import com.contatodo.adapters.outbound.persistence.mapper.ProductPersistenceMapper;
import com.contatodo.adapters.outbound.persistence.repository.ProductMongoRepository;
import com.contatodo.application.port.CompanyContextProvider;
import com.contatodo.shared.constants.AuthConstants;
import com.contatodo.shared.exceptions.ResourceNotFoundException;
import com.contatodo.domain.entities.Product;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.model.PageResult;
import com.contatodo.domain.repositories.ProductRepository;
import com.contatodo.shared.constants.ProductConstants;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Adapter implementing the product repository port.
 *
 * <p>All reads are company-scoped through {@link #buildBaseQuery()}, which
 * combines the existing filters with the current user's company context.</p>
 */
@Repository
public class ProductRepositoryAdapter implements ProductRepository {

    private final ProductMongoRepository productMongoRepository;
    private final ProductPersistenceMapper persistenceMapper;
    private final MongoTemplate mongoTemplate;
    private final CompanyContextProvider companyContextProvider;

    /**
     * Creates a product repository adapter.
     *
     * @param productMongoRepository Mongo repository.
     * @param persistenceMapper Persistence mapper.
     * @param mongoTemplate Mongo template.
     * @param companyContextProvider Company context provider.
     */
    public ProductRepositoryAdapter(
            ProductMongoRepository productMongoRepository,
            ProductPersistenceMapper persistenceMapper,
            MongoTemplate mongoTemplate,
            CompanyContextProvider companyContextProvider
    ) {
        this.productMongoRepository = productMongoRepository;
        this.persistenceMapper = persistenceMapper;
        this.mongoTemplate = mongoTemplate;
        this.companyContextProvider = companyContextProvider;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Product save(Product product) {
        ProductDocument document = persistenceMapper.toDocument(product);
        ProductDocument savedDocument = productMongoRepository.save(document);
        return persistenceMapper.toEntity(savedDocument);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Product> saveAll(List<Product> products) {
        if (products == null || products.isEmpty()) {
            return List.of();
        }
        List<ProductDocument> documents = products.stream()
                .map(persistenceMapper::toDocument)
                .toList();
        return productMongoRepository.saveAll(documents).stream()
                .map(persistenceMapper::toEntity)
                .toList();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<Product> findById(String id) {
        Query query = buildBaseQuery();
        query.addCriteria(Criteria.where("_id").is(id));
        ProductDocument document = mongoTemplate.findOne(query, ProductDocument.class);
        return document != null ? Optional.of(persistenceMapper.toEntity(document)) : Optional.empty();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<Product> findByIdAndCompany(CompanyOid companyOid, String id) {
        Query query = companyQuery(companyOid);
        query.addCriteria(Criteria.where("_id").is(id));
        ProductDocument document = mongoTemplate.findOne(query, ProductDocument.class);
        return document != null ? Optional.of(persistenceMapper.toEntity(document)) : Optional.empty();
    }

    /**
     * Retrieves the non-deleted products whose identifiers belong to the given company.
     *
     * <p>The lookup is company-scoped, so only products owned by {@code companyOid}
     * are returned. When {@code ids} is {@code null} or empty, no query is executed
     * and an empty list is returned.</p>
     *
     * @param companyOid Owning company identifier.
     * @param ids Product identifiers to resolve.
     * @return Matching products, or an empty list when no ids were provided.
     */
    @Override
    public List<Product> findByIds(CompanyOid companyOid, Collection<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        Query query = companyQuery(companyOid);
        query.addCriteria(Criteria.where("_id").in(ids));
        return toEntityList(query);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Product> findAll(CompanyOid companyOid) {
        return toEntityList(companyQuery(companyOid));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Product> findAllWithoutBranches(CompanyOid companyOid) {
        Query query = companyQuery(companyOid);
        query.addCriteria(new Criteria().orOperator(
                Criteria.where("branches").exists(false),
                Criteria.where("branches").is(null),
                Criteria.where("branches").size(0)
        ));
        return toEntityList(query);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PageResult<Product> findPage(
            CompanyOid companyOid,
            String name,
            String sortBy,
            boolean ascending,
            int page,
            int size
    ) {
        Query query = companyQuery(companyOid);
        String normalizedName = name != null ? name.trim() : "";
        if (!normalizedName.isEmpty()) {
            query.addCriteria(Criteria.where("name").regex(Pattern.quote(normalizedName), "i"));
        }

        long totalElements = mongoTemplate.count(query, ProductDocument.class);

        query.with(Sort.by(ascending ? Sort.Direction.ASC : Sort.Direction.DESC, toSortField(sortBy)));
        query.skip((long) page * size).limit(size);
        List<Product> items = toEntityList(query);

        return new PageResult<>(items, totalElements, page, size);
    }

    /**
     * Maps a whitelisted sort field to its document field.
     *
     * @param sortBy Sort field supplied by the caller.
     * @return Document field used for sorting.
     */
    private String toSortField(String sortBy) {
        return switch (sortBy) {
            case ProductConstants.PRODUCT_SORT_PRICE -> "unitPublicCost";
            case ProductConstants.PRODUCT_SORT_STOCK -> "stock";
            default -> "name";
        };
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<Product> findByCode(
            CompanyOid companyOid, String code, String branchOid, boolean onlyWithStock) {
        Query query = companyQuery(companyOid);
        query.addCriteria(Criteria.where("code").is(code));
        applyStockAvailability(query, branchOid, onlyWithStock);
        ProductDocument document = mongoTemplate.findOne(query, ProductDocument.class);
        return document != null ? Optional.of(persistenceMapper.toEntity(document)) : Optional.empty();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<Product> findByBarcode(
            CompanyOid companyOid, String barcode, String branchOid, boolean onlyWithStock) {
        Query query = companyQuery(companyOid);
        query.addCriteria(Criteria.where("barcode").is(barcode));
        applyStockAvailability(query, branchOid, onlyWithStock);
        ProductDocument document = mongoTemplate.findOne(query, ProductDocument.class);
        return document != null ? Optional.of(persistenceMapper.toEntity(document)) : Optional.empty();
    }

    /**
     * Searches non-deleted products by name within a company.
     *
     * <p>The search trims the input, rejects blank terms with an empty result, and
     * performs a case-insensitive substring match. Results are company-scoped and
     * ordered alphabetically by product name.</p>
     *
     * @param companyOid Owning company identifier.
     * @param name Name fragment to search for.
     * @param limit Maximum number of results, {@code null} returns every match.
     * @return Matching products ordered by name ascending, or an empty list when the
     *         search term is blank.
     */
    @Override
    public List<Product> findByName(
            CompanyOid companyOid, String name, Integer limit, String branchOid, boolean onlyWithStock) {
        String normalizedName = name != null ? name.trim() : "";
        if (normalizedName.isEmpty()) {
            return List.of();
        }

        Query query = companyQuery(companyOid);
        query.addCriteria(Criteria.where("name").regex(Pattern.quote(normalizedName), "i"));
        applyStockAvailability(query, branchOid, onlyWithStock);
        query.with(Sort.by(Sort.Direction.ASC, "name"));
        if (limit != null && limit > 0) {
            query.limit(limit);
        }
        return toEntityList(query);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<Product> findTopByOrderByCodeDesc() {
        Query query = buildBaseQuery();
        query.with(Sort.by(Sort.Direction.DESC, "code"));
        query.limit(1);
        ProductDocument document = mongoTemplate.findOne(query, ProductDocument.class);
        return document != null ? Optional.of(persistenceMapper.toEntity(document)) : Optional.empty();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Product> findByStockGreaterThan(CompanyOid companyOid, Integer stock) {
        Query query = companyQuery(companyOid);
        query.addCriteria(Criteria.where("stock").gt(stock));
        return toEntityList(query);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<Product> findByNameAndIsActiveTrue(String name) {
        Query query = buildBaseQuery();
        query.addCriteria(Criteria.where("name").is(name).and("isActive").is(true));
        ProductDocument document = mongoTemplate.findOne(query, ProductDocument.class);
        return document != null ? Optional.of(persistenceMapper.toEntity(document)) : Optional.empty();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean existsByCompanyAndBranchWithPositiveStock(CompanyOid companyOid, String branchOid) {
        Query query = companyQuery(companyOid);
        query.addCriteria(Criteria.where("branches").elemMatch(
                Criteria.where("branchOid").is(branchOid).and("quantity").gt(0)
        ));
        return mongoTemplate.exists(query, ProductDocument.class);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean existsByCompanyWithoutBranches(CompanyOid companyOid) {
        Query query = companyQuery(companyOid);
        query.addCriteria(new Criteria().orOperator(
                Criteria.where("branches").exists(false),
                Criteria.where("branches").is(null),
                Criteria.where("branches").size(0)
        ));
        return mongoTemplate.exists(query, ProductDocument.class);
    }

    private List<Product> toEntityList(Query query) {
        return mongoTemplate.find(query, ProductDocument.class).stream()
                .map(persistenceMapper::toEntity)
                .toList();
    }

    /**
     * Builds the company filter for a read query.
     *
     * <p>Records without a company are matched by {@code null}, so the
     * company-less products are still reachable.</p>
     *
     * @param companyOid Owning company, {@code null} keeps products without a company.
     * @return Query scoped to the given company.
     */
    private Query companyQuery(CompanyOid companyOid) {
        return Query.query(Criteria.where("companyOid").is(companyOid != null ? companyOid.value() : null));
    }

    /**
     * Restricts the query to products with positive stock when requested by sales.
     *
     * <p>When {@code onlyWithStock} is {@code false} the branch availability
     * filter keeps its existing behavior so acquisitions and transfers can still
     * locate products with zero stock (including legacy untracked products).
     * When it is {@code true} the aggregate stock must be greater than zero. If a
     * branch is also provided, stock must exist in that specific branch (no
     * legacy-untracked fallback), so a product is never offered for sale in a
     * branch that does not hold it.</p>
     *
     * @param query Query to restrict.
     * @param branchOid Branch identifier, {@code null} or blank disables the branch filter.
     * @param onlyWithStock Whether to require stock greater than zero for sales lookups.
     */
    private void applyStockAvailability(Query query, String branchOid, boolean onlyWithStock) {
        if (!onlyWithStock) {
            applyBranchAvailability(query, branchOid);
            return;
        }

        query.addCriteria(Criteria.where("stock").gt(0));
        if (branchOid == null || branchOid.isBlank()) {
            return;
        }

        query.addCriteria(Criteria.where("branches").elemMatch(
                Criteria.where("branchOid").is(branchOid).and("quantity").gt(0)));
    }

    /**
     * Restricts the query to products with stock available in the given branch.
     *
     * <p>A product matches when its branch assignment for {@code branchOid}
     * holds a positive quantity, or when it tracks no branches at all and its
     * aggregate stock is positive, preserving the behavior of legacy products
     * that predate branch tracking. A null or blank branch leaves the query
     * unfiltered.</p>
     *
     * @param query Query to restrict.
     * @param branchOid Branch identifier, {@code null} or blank disables the filter.
     */
    private void applyBranchAvailability(Query query, String branchOid) {
        if (branchOid == null || branchOid.isBlank()) {
            return;
        }
        Criteria branchStock = Criteria.where("branches").elemMatch(
                Criteria.where("branchOid").is(branchOid).and("quantity").gt(0));
        Criteria untracked = new Criteria().orOperator(
                Criteria.where("branches").exists(false),
                Criteria.where("branches").size(0));
        Criteria legacyStock = Criteria.where("stock").gt(0).andOperator(untracked);
        query.addCriteria(new Criteria().orOperator(branchStock, legacyStock));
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