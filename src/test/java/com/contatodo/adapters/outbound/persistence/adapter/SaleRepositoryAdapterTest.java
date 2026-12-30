package com.contatodo.adapters.outbound.persistence.adapter;

import com.contatodo.adapters.outbound.persistence.document.SaleDocument;
import com.contatodo.adapters.outbound.persistence.document.SaleNumberSequenceDocument;
import com.contatodo.adapters.outbound.persistence.mapper.SalePersistenceMapper;
import com.contatodo.adapters.outbound.persistence.repository.SaleMongoRepository;
import com.contatodo.domain.entities.Sale;
import com.contatodo.domain.entities.SaleProduct;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.model.SaleBranchFilter;
import org.bson.BsonRegularExpression;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.UpdateDefinition;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the keyset sales history lookup of
 * {@link SaleRepositoryAdapter}.
 */
@ExtendWith(MockitoExtension.class)
class SaleRepositoryAdapterTest {

    @Mock
    private SaleMongoRepository saleMongoRepository;

    @Mock
    private SalePersistenceMapper persistenceMapper;

    @Mock
    private MongoTemplate mongoTemplate;

    @InjectMocks
    private SaleRepositoryAdapter adapter;

    private final LocalDateTime start = LocalDateTime.of(2026, 9, 1, 0, 0, 0);
    private final LocalDateTime end = LocalDateTime.of(2026, 9, 30, 23, 59, 59);

    @Test
    void nextSaleNumberIncrementsAndReturnsTheCompanyCounter() {
        SaleNumberSequenceDocument sequence = new SaleNumberSequenceDocument();
        sequence.setValue(7L);
        stubSequenceExists(true);
        stubSequenceLookup(sequence);

        long result = adapter.nextSaleNumber(CompanyOid.of("company-1"));

        assertEquals(7L, result);

        ArgumentCaptor<Query> queryCaptor = ArgumentCaptor.forClass(Query.class);
        ArgumentCaptor<UpdateDefinition> updateCaptor = ArgumentCaptor.forClass(UpdateDefinition.class);
        ArgumentCaptor<FindAndModifyOptions> optionsCaptor = ArgumentCaptor.forClass(FindAndModifyOptions.class);
        verify(mongoTemplate).findAndModify(
                queryCaptor.capture(),
                updateCaptor.capture(),
                optionsCaptor.capture(),
                eq(SaleNumberSequenceDocument.class),
                eq(SaleNumberSequenceDocument.COLLECTION_NAME)
        );
        assertEquals("sale-number|company-1", queryCaptor.getValue().getQueryObject().get("_id"));
        assertEquals(new Document("$inc", new Document("value", 1)), updateCaptor.getValue().getUpdateObject());
        assertTrue(optionsCaptor.getValue().isUpsert());
        assertTrue(optionsCaptor.getValue().isReturnNew());
    }

    @Test
    void nextSaleNumberUsesAnEmptyCompanyKeyForRootSales() {
        SaleNumberSequenceDocument sequence = new SaleNumberSequenceDocument();
        sequence.setValue(3L);
        stubSequenceExists(true);
        stubSequenceLookup(sequence);

        long result = adapter.nextSaleNumber(null);

        assertEquals(3L, result);

        ArgumentCaptor<Query> queryCaptor = ArgumentCaptor.forClass(Query.class);
        verify(mongoTemplate).findAndModify(
                queryCaptor.capture(),
                any(UpdateDefinition.class),
                any(FindAndModifyOptions.class),
                eq(SaleNumberSequenceDocument.class),
                eq(SaleNumberSequenceDocument.COLLECTION_NAME)
        );
        assertEquals("sale-number|", queryCaptor.getValue().getQueryObject().get("_id"));
    }

    @Test
    void nextSaleNumberSeedsTheCounterFromTheHighestStoredSaleNumberOfTheCompany() {
        SaleDocument highest = new SaleDocument();
        highest.setSaleNumber(42L);
        stubSequenceExists(false);
        when(mongoTemplate.findOne(any(Query.class), eq(SaleDocument.class))).thenReturn(highest);
        SaleNumberSequenceDocument sequence = new SaleNumberSequenceDocument();
        sequence.setValue(43L);
        stubSequenceLookup(sequence);

        long result = adapter.nextSaleNumber(CompanyOid.of("company-1"));

        assertEquals(43L, result);

        ArgumentCaptor<Query> findOneCaptor = ArgumentCaptor.forClass(Query.class);
        verify(mongoTemplate).findOne(findOneCaptor.capture(), eq(SaleDocument.class));
        assertEquals("company-1", findOneCaptor.getValue().getQueryObject().get("companyOid"));
        assertEquals(-1, findOneCaptor.getValue().getSortObject().get("saleNumber"));
        assertEquals(1, findOneCaptor.getValue().getLimit());

        ArgumentCaptor<Query> seedQueryCaptor = ArgumentCaptor.forClass(Query.class);
        ArgumentCaptor<UpdateDefinition> seedUpdateCaptor = ArgumentCaptor.forClass(UpdateDefinition.class);
        verify(mongoTemplate).upsert(
                seedQueryCaptor.capture(),
                seedUpdateCaptor.capture(),
                eq(SaleNumberSequenceDocument.class),
                eq(SaleNumberSequenceDocument.COLLECTION_NAME)
        );
        assertEquals("sale-number|company-1", seedQueryCaptor.getValue().getQueryObject().get("_id"));
        assertEquals(
                new Document("$setOnInsert", new Document("value", 42L)),
                seedUpdateCaptor.getValue().getUpdateObject()
        );
    }

    @Test
    void nextSaleNumberSeedsZeroWhenNoSalesExist() {
        stubSequenceExists(false);
        when(mongoTemplate.findOne(any(Query.class), eq(SaleDocument.class))).thenReturn(null);
        stubSequenceLookup(null);

        assertThrows(IllegalStateException.class, () -> adapter.nextSaleNumber(CompanyOid.of("company-1")));

        ArgumentCaptor<UpdateDefinition> seedUpdateCaptor = ArgumentCaptor.forClass(UpdateDefinition.class);
        verify(mongoTemplate).upsert(
                any(Query.class),
                seedUpdateCaptor.capture(),
                eq(SaleNumberSequenceDocument.class),
                eq(SaleNumberSequenceDocument.COLLECTION_NAME)
        );
        assertEquals(
                new Document("$setOnInsert", new Document("value", 0L)),
                seedUpdateCaptor.getValue().getUpdateObject()
        );
    }

    private void stubSequenceExists(boolean exists) {
        when(mongoTemplate.exists(
                any(Query.class),
                eq(SaleNumberSequenceDocument.COLLECTION_NAME)
        )).thenReturn(exists);
    }

    private void stubSequenceLookup(SaleNumberSequenceDocument sequence) {
        when(mongoTemplate.findAndModify(
                any(Query.class),
                any(UpdateDefinition.class),
                any(FindAndModifyOptions.class),
                eq(SaleNumberSequenceDocument.class),
                eq(SaleNumberSequenceDocument.COLLECTION_NAME)
        )).thenReturn(sequence);
    }

    @Test
    void findCursorPageScopesByCompanyAppliesDateRangeAndCombinesNameWithCursor() {
        SaleDocument document = new SaleDocument();
        document.setId("s1");
        Sale sale = Sale.builder()
                .products(List.of(SaleProduct.builder()
                        .productOid("p1")
                        .productName("Ceviche")
                        .quantity(1)
                        .partialPrice(18.0)
                        .build()))
                .userOid("user-1")
                .build();

        when(mongoTemplate.find(any(Query.class), eq(SaleDocument.class))).thenReturn(List.of(document));
        when(persistenceMapper.toEntity(document)).thenReturn(sale);

        List<Sale> result = adapter.findCursorPageBySaleDateBetween(
                CompanyOid.of("company-1"), start, end, SaleBranchFilter.all(), "  ceviche  ", "total", false,
                120.0, null, "s1", 11, true);

        assertEquals(List.of(sale), result);

        Query findQuery = captureQuery();
        assertEquals("company-1", findQuery.getQueryObject().get("companyOid"));
        Document dateRange = (Document) findQuery.getQueryObject().get("saleDate");
        assertEquals(start, dateRange.get("$gte"));
        assertEquals(end, dateRange.get("$lte"));

        List<?> combined = (List<?>) findQuery.getQueryObject().get("$and");
        assertEquals(2, combined.size());
        assertTrue(containsKey(findQuery.getQueryObject(), "products.productName"));
        assertTrue(containsKey(findQuery.getQueryObject(), "productName"));
        assertTrue(regexPatterns(findQuery.getQueryObject()).contains(Pattern.quote("ceviche")));
        assertTrue(containsKey(findQuery.getQueryObject(), "totalSalePrice"));

        assertEquals(11, findQuery.getLimit());
        assertEquals(-1, findQuery.getSortObject().get("totalSalePrice"));
        assertEquals(-1, findQuery.getSortObject().get("_id"));
    }

    @Test
    void findCursorPageOmitsNameFilterAndSortsByDateDescendingByDefault() {
        when(mongoTemplate.find(any(Query.class), eq(SaleDocument.class))).thenReturn(List.of());

        adapter.findCursorPageBySaleDateBetween(
                CompanyOid.of("company-1"), start, end, SaleBranchFilter.all(), "   ", "date", false, null, null, null, 6, true);

        Query findQuery = captureQuery();
        assertFalse(findQuery.getQueryObject().containsKey("$and"));
        assertFalse(findQuery.getQueryObject().containsKey("$or"));
        assertEquals(6, findQuery.getLimit());
        assertEquals(-1, findQuery.getSortObject().get("saleDate"));
        assertEquals(-1, findQuery.getSortObject().get("_id"));
    }

    @Test
    void findCursorPageSortsByDateAscendingWhenRequested() {
        when(mongoTemplate.find(any(Query.class), eq(SaleDocument.class))).thenReturn(List.of());

        adapter.findCursorPageBySaleDateBetween(
                null, start, end, SaleBranchFilter.all(), null, "date", true, null, null, null, 10, true);

        Query findQuery = captureQuery();
        assertTrue(findQuery.getQueryObject().containsKey("companyOid"));
        assertEquals(1, findQuery.getSortObject().get("saleDate"));
        assertEquals(1, findQuery.getSortObject().get("_id"));
    }

    @Test
    void findCursorPageQueriesBackwardsInReverseOrder() {
        when(mongoTemplate.find(any(Query.class), eq(SaleDocument.class))).thenReturn(List.of());
        LocalDateTime boundary = LocalDateTime.of(2026, 9, 15, 12, 0, 0);

        adapter.findCursorPageBySaleDateBetween(
                CompanyOid.of("company-1"), start, end, SaleBranchFilter.all(), null, "date", false,
                null, boundary, "s1", 11, false);

        Query findQuery = captureQuery();
        assertTrue(containsKey(findQuery.getQueryObject(), "$gt"));
        assertEquals(1, findQuery.getSortObject().get("saleDate"));
        assertEquals(1, findQuery.getSortObject().get("_id"));
        assertEquals(11, findQuery.getLimit());
    }

    @Test
    void findCursorPageFiltersByTrimmedBranchWhenBranchIsProvided() {
        when(mongoTemplate.find(any(Query.class), eq(SaleDocument.class))).thenReturn(List.of());

        adapter.findCursorPageBySaleDateBetween(
                CompanyOid.of("company-1"), start, end, SaleBranchFilter.byBranch("  branch-1  "), null, "date", false,
                null, null, null, 11, true);

        Query findQuery = captureQuery();
        assertEquals("company-1", findQuery.getQueryObject().get("companyOid"));
        assertEquals("branch-1", findQuery.getQueryObject().get("branchOid"));
        assertFalse(findQuery.getQueryObject().containsKey("$and"));
    }

    @Test
    void findCursorPageOmitsBranchCriteriaWhenBranchIsBlank() {
        when(mongoTemplate.find(any(Query.class), eq(SaleDocument.class))).thenReturn(List.of());

        adapter.findCursorPageBySaleDateBetween(
                CompanyOid.of("company-1"), start, end, SaleBranchFilter.byBranch("   "), null, "date", false,
                null, null, null, 11, true);

        assertFalse(captureQuery().getQueryObject().containsKey("branchOid"));
    }

    @Test
    void findBySaleDateBetweenScopesByCompanyBranchAndDateRange() {
        when(mongoTemplate.find(any(Query.class), eq(SaleDocument.class))).thenReturn(List.of());

        adapter.findBySaleDateBetween(CompanyOid.of("company-1"), start, end, SaleBranchFilter.byBranch("branch-2"));

        Query findQuery = captureQuery();
        assertEquals("company-1", findQuery.getQueryObject().get("companyOid"));
        assertEquals("branch-2", findQuery.getQueryObject().get("branchOid"));
        Document dateRange = (Document) findQuery.getQueryObject().get("saleDate");
        assertEquals(start, dateRange.get("$gte"));
        assertEquals(end, dateRange.get("$lte"));
    }

    @Test
    void findBySaleDateOmitsBranchCriteriaWhenScopeIsAllBranches() {
        when(mongoTemplate.find(any(Query.class), eq(SaleDocument.class))).thenReturn(List.of());

        adapter.findBySaleDate(CompanyOid.of("company-1"), start.toLocalDate(), SaleBranchFilter.all());

        Query findQuery = captureQuery();
        assertEquals("company-1", findQuery.getQueryObject().get("companyOid"));
        assertFalse(findQuery.getQueryObject().containsKey("branchOid"));
        assertTrue(findQuery.getQueryObject().containsKey("saleDate"));
    }

    @Test
    void findBySaleDateBetweenMatchesNullOrMissingBranchWhenWithoutBranchScope() {
        when(mongoTemplate.find(any(Query.class), eq(SaleDocument.class))).thenReturn(List.of());

        adapter.findBySaleDateBetween(
                CompanyOid.of("company-1"), start, end, SaleBranchFilter.withoutBranch());

        Document queryObject = captureQuery().getQueryObject();
        assertEquals("company-1", queryObject.get("companyOid"));
        assertTrue(queryObject.containsKey("branchOid"));
        assertEquals(null, queryObject.get("branchOid"));
    }

    @Test
    void findCursorPageMatchesNullOrMissingBranchWhenWithoutBranchScope() {
        when(mongoTemplate.find(any(Query.class), eq(SaleDocument.class))).thenReturn(List.of());

        adapter.findCursorPageBySaleDateBetween(
                CompanyOid.of("company-1"), start, end, SaleBranchFilter.withoutBranch(), null, "date", false,
                null, null, null, 11, true);

        Document queryObject = captureQuery().getQueryObject();
        assertTrue(queryObject.containsKey("branchOid"));
        assertEquals(null, queryObject.get("branchOid"));
    }

    @Test
    void findBySaleDateBetweenOmitsBranchCriteriaWhenFilterIsNull() {
        when(mongoTemplate.find(any(Query.class), eq(SaleDocument.class))).thenReturn(List.of());

        adapter.findBySaleDateBetween(CompanyOid.of("company-1"), start, end, null);

        assertFalse(captureQuery().getQueryObject().containsKey("branchOid"));
    }

    private Query captureQuery() {
        ArgumentCaptor<Query> captor = ArgumentCaptor.forClass(Query.class);
        verify(mongoTemplate).find(captor.capture(), eq(SaleDocument.class));
        return captor.getValue();
    }

    private boolean containsKey(Object node, String key) {
        if (node instanceof Document document) {
            if (document.containsKey(key)) {
                return true;
            }
            return document.values().stream().anyMatch(value -> containsKey(value, key));
        }
        if (node instanceof List<?> list) {
            return list.stream().anyMatch(value -> containsKey(value, key));
        }
        return false;
    }

    private List<String> regexPatterns(Object node) {
        List<String> patterns = new ArrayList<>();
        collectRegexPatterns(node, patterns);
        return patterns;
    }

    private void collectRegexPatterns(Object node, List<String> patterns) {
        if (node instanceof Document document) {
            document.values().forEach(value -> collectRegexPatterns(value, patterns));
        } else if (node instanceof List<?> list) {
            list.forEach(value -> collectRegexPatterns(value, patterns));
        } else if (node instanceof BsonRegularExpression regex) {
            patterns.add(regex.getPattern());
        } else if (node instanceof Pattern pattern) {
            patterns.add(pattern.pattern());
        }
    }
}
