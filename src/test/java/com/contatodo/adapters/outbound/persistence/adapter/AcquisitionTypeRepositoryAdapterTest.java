package com.contatodo.adapters.outbound.persistence.adapter;

import com.contatodo.adapters.outbound.persistence.document.AcquisitionTypeDocument;
import com.contatodo.adapters.outbound.persistence.mapper.AcquisitionTypePersistenceMapper;
import com.contatodo.adapters.outbound.persistence.repository.AcquisitionTypeMongoRepository;
import com.contatodo.domain.model.CompanyOid;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the company scoping queries of {@link AcquisitionTypeRepositoryAdapter}.
 */
@ExtendWith(MockitoExtension.class)
class AcquisitionTypeRepositoryAdapterTest {

    @Mock
    private AcquisitionTypeMongoRepository acquisitionTypeMongoRepository;

    @Mock
    private AcquisitionTypePersistenceMapper persistenceMapper;

    @Mock
    private MongoTemplate mongoTemplate;

    @InjectMocks
    private AcquisitionTypeRepositoryAdapter adapter;

    @Test
    void findActiveAndNotDeletedByCompanyScopesStrictlyToTheCompany() {
        when(mongoTemplate.find(any(Query.class), eq(AcquisitionTypeDocument.class)))
                .thenReturn(List.of());

        adapter.findActiveAndNotDeletedByCompany(CompanyOid.of("company-1"));

        Query query = captureFindQuery();
        assertEquals("company-1", query.getQueryObject().get("companyOid"));
    }

    @Test
    void findAllNotDeletedByCompanyScopesStrictlyToTheCompany() {
        when(mongoTemplate.find(any(Query.class), eq(AcquisitionTypeDocument.class)))
                .thenReturn(List.of());

        adapter.findAllNotDeletedByCompany(CompanyOid.of("company-1"));

        Query query = captureFindQuery();
        assertEquals("company-1", query.getQueryObject().get("companyOid"));
    }

    @Test
    void findByIdAndCompanyOrGlobalKeepsLegacyTypesClaimable() {
        when(mongoTemplate.findOne(any(Query.class), eq(AcquisitionTypeDocument.class)))
                .thenReturn(null);

        adapter.findByIdAndCompanyOrGlobal("t-1", CompanyOid.of("company-1"));

        Query query = captureFindOneQuery();
        Object companyCriterion = query.getQueryObject().get("companyOid");
        assertTrue(companyCriterion instanceof Document);
        List<?> companyValues = ((Document) companyCriterion).getList("$in", Object.class);
        assertTrue(companyValues.contains("company-1"));
        assertTrue(companyValues.contains(null));
    }

    private Query captureFindQuery() {
        ArgumentCaptor<Query> captor = ArgumentCaptor.forClass(Query.class);
        verify(mongoTemplate).find(captor.capture(),
                eq(AcquisitionTypeDocument.class));
        return captor.getValue();
    }

    private Query captureFindOneQuery() {
        ArgumentCaptor<Query> captor = ArgumentCaptor.forClass(Query.class);
        verify(mongoTemplate).findOne(captor.capture(),
                eq(AcquisitionTypeDocument.class));
        return captor.getValue();
    }
}
