package com.contatodo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.MongoTransactionManager;

/**
 * MongoDB transaction configuration.
 *
 * <p>Requires MongoDB to run as a replica set (single-node is enough).</p>
 */
@Configuration
public class MongoTransactionConfig {

    /**
     * Creates the MongoDB transaction manager used by {@code @Transactional}.
     *
     * @param dbFactory Mongo database factory.
     * @return Transaction manager.
     */
    @Bean
    MongoTransactionManager transactionManager(MongoDatabaseFactory dbFactory) {
        return new MongoTransactionManager(dbFactory);
    }
}
