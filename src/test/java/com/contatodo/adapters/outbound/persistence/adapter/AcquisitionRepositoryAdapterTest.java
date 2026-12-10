package com.contatodo.adapters.outbound.persistence.adapter;

import com.contatodo.adapters.outbound.persistence.document.AcquisitionDocument;
import com.contatodo.adapters.outbound.persistence.mapper.AcquisitionPersistenceMapper;
import com.contatodo.adapters.outbound.persistence.repository.AcquisitionMongoRepository;
import com.contatodo.application.port.CompanyContextProvider;
import com.contatodo.domain.entities.Acquisition;
import com.contatodo.domain.model.CompanyOid;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the keyset acquisitions lookup of
 * {@link AcquisitionRepositoryAdapter}.
 */
@ExtendWith(MockitoExtension.class)
class AcquisitionRepositoryAdapterTest {

    @Mock
    private AcquisitionMongoRepository acquisitionMongoRepository;

    @Mock
    private AcquisitionPersistenceMapper persistenceMapper;

    @Mock
    private MongoTemplate mongoTemplate;

    @Mock
    private CompanyContextProvider companyContextProvider;

    @InjectMocks
    private AcquisitionRepositoryAdapter adapter;

    private final LocalDateTime start = LocalDateTime.of(2026, 9, 1, 0, 0, 0);
    private final LocalDateTime end = LocalDateTime.of(2026, 9, 30, 23, 59, 59);

    @Test
    void findCursorPageScopesByCompanyRangeAndDeletionFlagWithoutCursor() {
        when(mongoTemplate.find(any(Query.class), eq(AcquisitionDocument.class))).thenReturn(List.of());

        adapter.findCursorPageByAcquisitionDateBetween(
                CompanyOid.of("company-1"), start, end, null, null, 11, true);

        Query findQuery = captureQuery();
        assertEquals("company-1", findQuery.getQueryObject().get("companyOid"));
        Document dateRange = (Document) findQuery.getQueryObject().get("acquisitionDate");
        assertEquals(start, dateRange.get("$gte"));
        assertEquals(end, dateRange.get("$lte"));
        assertEquals(Boolean.FALSE, findQuery.getQueryObject().get("isDeleted"));

        assertFalse(findQuery.getQueryObject().containsKey("$or"));
        assertFalse(findQuery.getQueryObject().containsKey("$and"));
        assertEquals(11, findQuery.getLimit());
        assertEquals(-1, findQuery.getSortObject().get("acquisitionDate"));
        assertEquals(-1, findQuery.getSortObject().get("_id"));
    }

    @Test
    void findCursorPageForwardUsesOlderDatesAndLowerIdsAsBoundary() {
        when(mongoTemplate.find(any(Query.class), eq(AcquisitionDocument.class))).thenReturn(List.of());
        LocalDateTime boundary = LocalDateTime.of(2026, 9, 15, 12, 0, 0);
        String boundaryId = new ObjectId().toHexString();

        adapter.findCursorPageByAcquisitionDateBetween(
                CompanyOid.of("company-1"), start, end, boundary, boundaryId, 11, true);

        Query findQuery = captureQuery();
        List<?> branches = (List<?>) findQuery.getQueryObject().get("$or");
        Document dateBranch = (Document) branches.get(0);
        assertEquals(boundary, ((Document) dateBranch.get("acquisitionDate")).get("$lt"));
        Document tieBreaker = (Document) branches.get(1);
        List<?> tieBreakerBranches = (List<?>) tieBreaker.get("$and");
        Document idCriteria = (Document) tieBreakerBranches.get(1);
        assertEquals(new ObjectId(boundaryId), ((Document) idCriteria.get("_id")).get("$lt"));
        assertEquals(-1, findQuery.getSortObject().get("acquisitionDate"));
        assertEquals(-1, findQuery.getSortObject().get("_id"));
    }

    @Test
    void findCursorPageBackwardUsesNewerDatesAndHigherIdsAsBoundary() {
        when(mongoTemplate.find(any(Query.class), eq(AcquisitionDocument.class))).thenReturn(List.of());
        LocalDateTime boundary = LocalDateTime.of(2026, 9, 15, 12, 0, 0);
        String boundaryId = new ObjectId().toHexString();

        adapter.findCursorPageByAcquisitionDateBetween(
                CompanyOid.of("company-1"), start, end, boundary, boundaryId, 6, false);

        Query findQuery = captureQuery();
        List<?> branches = (List<?>) findQuery.getQueryObject().get("$or");
        Document dateBranch = (Document) branches.get(0);
        assertEquals(boundary, ((Document) dateBranch.get("acquisitionDate")).get("$gt"));
        Document tieBreaker = (Document) branches.get(1);
        List<?> tieBreakerBranches = (List<?>) tieBreaker.get("$and");
        Document idCriteria = (Document) tieBreakerBranches.get(1);
        assertEquals(new ObjectId(boundaryId), ((Document) idCriteria.get("_id")).get("$gt"));
        assertEquals(1, findQuery.getSortObject().get("acquisitionDate"));
        assertEquals(1, findQuery.getSortObject().get("_id"));
        assertEquals(6, findQuery.getLimit());
    }

    @Test
    void findCursorPageMapsDocumentsToEntities() {
        AcquisitionDocument document = new AcquisitionDocument();
        document.setId("a1");
        Acquisition acquisition = Acquisition.builder()
                .id("a1")
                .acquisitionTypeOid("type-1")
                .productName("Fuel")
                .quantity(1)
                .realCost(10.0)
                .byUserOid("user-1")
                .build();
        when(mongoTemplate.find(any(Query.class), eq(AcquisitionDocument.class))).thenReturn(List.of(document));
        when(persistenceMapper.toEntity(document)).thenReturn(acquisition);

        List<Acquisition> result = adapter.findCursorPageByAcquisitionDateBetween(
                null, start, end, null, null, 10, true);

        assertEquals(List.of(acquisition), result);
        Query findQuery = captureQuery();
        assertTrue(findQuery.getQueryObject().containsKey("companyOid"));
    }

    private Query captureQuery() {
        ArgumentCaptor<Query> captor = ArgumentCaptor.forClass(Query.class);
        verify(mongoTemplate).find(captor.capture(), eq(AcquisitionDocument.class));
        return captor.getValue();
    }
}
