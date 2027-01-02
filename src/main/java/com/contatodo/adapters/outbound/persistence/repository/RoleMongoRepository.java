package com.contatodo.adapters.outbound.persistence.repository;

import com.contatodo.adapters.outbound.persistence.document.RoleDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * Spring Data MongoDB repository for roles.
 */
public interface RoleMongoRepository extends MongoRepository<RoleDocument, String> {
}
