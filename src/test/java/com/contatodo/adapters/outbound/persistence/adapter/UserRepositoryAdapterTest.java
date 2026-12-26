package com.contatodo.adapters.outbound.persistence.adapter;

import com.contatodo.adapters.outbound.persistence.document.UserDocument;
import com.contatodo.adapters.outbound.persistence.mapper.UserPersistenceMapper;
import com.contatodo.adapters.outbound.persistence.repository.UserMongoRepository;
import com.contatodo.application.port.CompanyContextProvider;
import com.contatodo.domain.entities.User;
import com.contatodo.domain.model.CompanyOid;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the branch-scoped user lookup of {@link UserRepositoryAdapter}.
 */
@ExtendWith(MockitoExtension.class)
class UserRepositoryAdapterTest {

    @Mock
    private UserMongoRepository userMongoRepository;

    @Mock
    private UserPersistenceMapper persistenceMapper;

    @Mock
    private MongoTemplate mongoTemplate;

    @Mock
    private CompanyContextProvider companyContextProvider;

    @InjectMocks
    private UserRepositoryAdapter adapter;

    @Test
    void findActiveByCompanyAndBranchOidFiltersCompanyBranchAndActiveNonDeletedUsers() {
        UserDocument document = new UserDocument();
        document.setId("u-1");
        User user = User.builder()
                .id("u-1")
                .userName("ana")
                .email("ana@example.com")
                .password("secret")
                .name("Ana")
                .build();
        when(mongoTemplate.find(any(Query.class), eq(UserDocument.class))).thenReturn(List.of(document));
        when(persistenceMapper.toEntity(document)).thenReturn(user);

        List<User> result = adapter.findActiveByCompanyAndBranchOid(
                CompanyOid.of("company-1"), "branch-1");

        assertEquals(List.of(user), result);
        ArgumentCaptor<Query> captor = ArgumentCaptor.forClass(Query.class);
        verify(mongoTemplate).find(captor.capture(), eq(UserDocument.class));
        assertEquals("company-1", captor.getValue().getQueryObject().get("companyOid"));
        assertEquals("branch-1", captor.getValue().getQueryObject().get("branchOid"));
        assertEquals(false, captor.getValue().getQueryObject().get("isDeleted"));
        assertEquals(true, captor.getValue().getQueryObject().get("isActive"));
    }
}
