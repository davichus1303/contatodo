package com.contatodo.adapters.outbound.persistence.repository;

import com.contatodo.adapters.outbound.persistence.document.ProductTransferDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * Spring Data MongoDB repository for product transfers.
 */
public interface ProductTransferMongoRepository extends MongoRepository<ProductTransferDocument, String> {
}
