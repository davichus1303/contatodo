package com.contatodo.adapters.outbound.persistence.adapter;

import com.contatodo.adapters.outbound.persistence.document.BranchDocument;
import com.contatodo.adapters.outbound.persistence.mapper.BranchPersistenceMapper;
import com.contatodo.adapters.outbound.persistence.repository.BranchMongoRepository;
import com.contatodo.domain.entities.Branch;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.repositories.BranchRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Adapter implementing the branch repository port.
 */
@Repository
public class BranchRepositoryAdapter implements BranchRepository {

    private final BranchMongoRepository branchMongoRepository;
    private final BranchPersistenceMapper persistenceMapper;

    /**
     * Creates a branch repository adapter.
     *
     * @param branchMongoRepository Mongo repository.
     * @param persistenceMapper Persistence mapper.
     */
    public BranchRepositoryAdapter(
            BranchMongoRepository branchMongoRepository,
            BranchPersistenceMapper persistenceMapper
    ) {
        this.branchMongoRepository = branchMongoRepository;
        this.persistenceMapper = persistenceMapper;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Branch save(Branch branch) {
        BranchDocument document = persistenceMapper.toDocument(branch);
        BranchDocument savedDocument = branchMongoRepository.save(document);
        return persistenceMapper.toEntity(savedDocument);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Branch> findAllNotDeletedByCompany(CompanyOid companyOid) {
        String companyValue = companyOid != null ? companyOid.value() : null;
        return persistenceMapper.toEntityList(
                branchMongoRepository.findByIsDeleteFalseAndCompanyOidOrderByNameAsc(companyValue)
        );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Branch> findActiveByCompany(CompanyOid companyOid) {
        String companyValue = companyOid != null ? companyOid.value() : null;
        return persistenceMapper.toEntityList(
                branchMongoRepository.findByIsActiveTrueAndIsDeleteFalseAndCompanyOidOrderByNameAsc(companyValue)
        );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<Branch> findNotDeletedByCompanyAndOid(CompanyOid companyOid, String branchOid) {
        String companyValue = companyOid != null ? companyOid.value() : null;
        return branchMongoRepository.findByIsDeleteFalseAndCompanyOidAndId(companyValue, branchOid)
                .map(persistenceMapper::toEntity);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<Branch> findNotDeletedById(String branchOid) {
        return branchMongoRepository.findByIsDeleteFalseAndId(branchOid)
                .map(persistenceMapper::toEntity);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<Branch> findNotDeletedByCompanyAndName(CompanyOid companyOid, String name) {
        String companyValue = companyOid != null ? companyOid.value() : null;
        return branchMongoRepository.findByIsDeleteFalseAndCompanyOidAndName(companyValue, name)
                .map(persistenceMapper::toEntity);
    }
}
