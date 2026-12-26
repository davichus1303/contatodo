package com.contatodo.adapters.outbound.persistence.adapter;

import com.contatodo.adapters.outbound.persistence.document.RoleDocument;
import com.contatodo.adapters.outbound.persistence.mapper.RolePersistenceMapper;
import com.contatodo.adapters.outbound.persistence.repository.RoleMongoRepository;
import com.contatodo.domain.entities.Role;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.repositories.RoleRepository;
import com.contatodo.shared.constants.AuthConstants;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Adapter implementing the role repository port.
 *
 * <p>Company-scoped reads match the owning {@code companyOid} plus documents
 * without one, which are the shared legacy roles pending a company claim. The
 * global {@code Root} role is never part of the catalog scope; it is resolved
 * by id for permission checks.</p>
 */
@Repository
public class RoleRepositoryAdapter implements RoleRepository {

    private final RoleMongoRepository roleMongoRepository;
    private final RolePersistenceMapper persistenceMapper;
    private final MongoTemplate mongoTemplate;

    /**
     * Creates a role repository adapter.
     *
     * @param roleMongoRepository Mongo repository.
     * @param persistenceMapper Persistence mapper.
     * @param mongoTemplate Mongo template.
     */
    public RoleRepositoryAdapter(
            RoleMongoRepository roleMongoRepository,
            RolePersistenceMapper persistenceMapper,
            MongoTemplate mongoTemplate
    ) {
        this.roleMongoRepository = roleMongoRepository;
        this.persistenceMapper = persistenceMapper;
        this.mongoTemplate = mongoTemplate;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Role save(Role role) {
        RoleDocument document = persistenceMapper.toDocument(role);
        RoleDocument savedDocument = roleMongoRepository.save(document);
        return persistenceMapper.toEntity(savedDocument);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<Role> findById(String id) {
        return roleMongoRepository.findById(id).map(persistenceMapper::toEntity);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Role> findAllNotDeletedByCompanyOrGlobal(CompanyOid companyOid) {
        Query query = companyScopeQuery(companyOid);
        query.addCriteria(Criteria.where("isDeleted").is(false));
        query.with(Sort.by(Sort.Direction.ASC, "name"));
        return mongoTemplate.find(query, RoleDocument.class).stream()
                .map(persistenceMapper::toEntity)
                .toList();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<Role> findByIdAndCompanyOrGlobal(String id, CompanyOid companyOid) {
        Query query = companyScopeQuery(companyOid);
        query.addCriteria(Criteria.where("_id").is(id));
        return Optional.ofNullable(mongoTemplate.findOne(query, RoleDocument.class))
                .map(persistenceMapper::toEntity);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<Role> findByNameAndCompany(String name, CompanyOid companyOid) {
        Query query = Query.query(Criteria.where("companyOid").is(companyOid.value())
                .and("name").is(name));
        return Optional.ofNullable(mongoTemplate.findOne(query, RoleDocument.class))
                .map(persistenceMapper::toEntity);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Role> findAllNotDeletedGlobal() {
        Query query = Query.query(Criteria.where("isDeleted").is(false)
                .and("companyOid").is(null));
        return mongoTemplate.find(query, RoleDocument.class).stream()
                .map(persistenceMapper::toEntity)
                .toList();
    }

    /**
     * Builds the catalog visibility scope: the company roles plus the shared
     * legacy roles, excluding the global {@code Root} role.
     *
     * @param companyOid Owning company identifier.
     * @return Query restricted to the visible role scope.
     */
    private Query companyScopeQuery(CompanyOid companyOid) {
        return Query.query(new Criteria().andOperator(
                Criteria.where("companyOid").in(companyOid.value(), null),
                Criteria.where("name").not().regex("^" + AuthConstants.ROOT_ROLE_NAME + "$", "i")
        ));
    }
}
