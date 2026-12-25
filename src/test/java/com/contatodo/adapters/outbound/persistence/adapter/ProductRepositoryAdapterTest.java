package com.contatodo.adapters.outbound.persistence.adapter;

import com.contatodo.adapters.outbound.persistence.document.ProductDocument;
import com.contatodo.adapters.outbound.persistence.mapper.ProductPersistenceMapper;
import com.contatodo.adapters.outbound.persistence.repository.ProductMongoRepository;
import com.contatodo.application.port.CompanyContextProvider;
import com.contatodo.domain.entities.Product;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.model.PageResult;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the paginated product lookup of {@link ProductRepositoryAdapter}.
 */
@ExtendWith(MockitoExtension.class)
class ProductRepositoryAdapterTest {

    @Mock
    private ProductMongoRepository productMongoRepository;

    @Mock
    private ProductPersistenceMapper persistenceMapper;

    @Mock
    private MongoTemplate mongoTemplate;

    @Mock
    private CompanyContextProvider companyContextProvider;

    @InjectMocks
    private ProductRepositoryAdapter adapter;

    @Test
    void findPageScopesByCompanyFiltersByNameAndAppliesWindow() {
        ProductDocument document = new ProductDocument();
        document.setId("p1");
        document.setName("Cafe");
        Product product = Product.builder().id("p1").name("Cafe").build();

        when(mongoTemplate.count(any(Query.class), eq(ProductDocument.class))).thenReturn(25L);
        when(mongoTemplate.find(any(Query.class), eq(ProductDocument.class))).thenReturn(List.of(document));
        when(persistenceMapper.toEntity(document)).thenReturn(product);

        PageResult<Product> result = adapter.findPage(
                CompanyOid.of("company-1"), "  cafe  ", "price", false, 1, 10);

        assertEquals(List.of(product), result.items());
        assertEquals(25L, result.totalElements());
        assertEquals(1, result.page());
        assertEquals(10, result.size());
        assertEquals(3, result.totalPages());

        Query countQuery = captureQuery(true);
        assertEquals("company-1", countQuery.getQueryObject().get("companyOid"));
        Pattern namePattern = (Pattern) countQuery.getQueryObject().get("name");
        assertEquals(Pattern.quote("cafe"), namePattern.pattern());
        assertTrue((namePattern.flags() & Pattern.CASE_INSENSITIVE) != 0);

        Query findQuery = captureQuery(false);
        assertEquals(10L, findQuery.getSkip());
        assertEquals(10, findQuery.getLimit());
        Document sort = findQuery.getSortObject();
        assertEquals(-1, sort.get("unitPublicCost"));
    }

    @Test
    void findPageKeepsCompanyScopeAndDefaultsToNameAscendingWithoutNameFilter() {
        when(mongoTemplate.count(any(Query.class), eq(ProductDocument.class))).thenReturn(0L);
        when(mongoTemplate.find(any(Query.class), eq(ProductDocument.class))).thenReturn(List.of());

        adapter.findPage(null, "   ", "name", true, 0, 5);

        Query findQuery = captureQuery(false);
        assertTrue(findQuery.getQueryObject().containsKey("companyOid"));
        assertFalse(findQuery.getQueryObject().containsKey("name"));
        assertEquals(0L, findQuery.getSkip());
        assertEquals(5, findQuery.getLimit());
        assertEquals(1, findQuery.getSortObject().get("name"));
    }

    @Test
    void findPageMapsStockSortToDocumentField() {
        when(mongoTemplate.count(any(Query.class), eq(ProductDocument.class))).thenReturn(0L);
        when(mongoTemplate.find(any(Query.class), eq(ProductDocument.class))).thenReturn(List.of());

        adapter.findPage(CompanyOid.of("company-1"), null, "stock", false, 0, 10);

        Query findQuery = captureQuery(false);
        assertEquals(-1, findQuery.getSortObject().get("stock"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void existsByCompanyAndBranchWithPositiveStockMatchesEmbeddedBranchQuantities() {
        when(mongoTemplate.exists(any(Query.class), eq(ProductDocument.class))).thenReturn(true);

        boolean result = adapter.existsByCompanyAndBranchWithPositiveStock(
                CompanyOid.of("company-1"), "branch-1");

        assertTrue(result);
        ArgumentCaptor<Query> captor = ArgumentCaptor.forClass(Query.class);
        verify(mongoTemplate).exists(captor.capture(), eq(ProductDocument.class));
        Map<String, Object> queryObject = captor.getValue().getQueryObject();
        assertEquals("company-1", queryObject.get("companyOid"));
        Map<String, Object> branches = (Map<String, Object>) queryObject.get("branches");
        Map<String, Object> elemMatch = (Map<String, Object>) branches.get("$elemMatch");
        assertEquals("branch-1", elemMatch.get("branchOid"));
        assertEquals(0, ((Map<String, Object>) elemMatch.get("quantity")).get("$gt"));
    }

    private Query captureQuery(boolean countQuery) {
        ArgumentCaptor<Query> captor = ArgumentCaptor.forClass(Query.class);
        if (countQuery) {
            verify(mongoTemplate).count(captor.capture(), eq(ProductDocument.class));
        } else {
            verify(mongoTemplate).find(captor.capture(), eq(ProductDocument.class));
        }
        return captor.getValue();
    }
}
