package com.architecture.adapter.mongo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.MongoTransactionManager;

/**
 * Gestionnaire de transactions MongoDB, que Spring Boot ne déclare pas de lui-même.
 * <p>
 * Les opérations faites par les repositories et {@code MongoOperations} pendant une transaction
 * Spring s'exécutent dans la session MongoDB de cette transaction. Les transactions exigent un
 * replica set : un replica set à un seul nœud suffit (voir {@code compose.yaml}).
 */
@Configuration(proxyBeanMethods = false)
public class MongoTransactionConfiguration {

    @Bean
    MongoTransactionManager transactionManager(MongoDatabaseFactory databaseFactory) {
        return new MongoTransactionManager(databaseFactory);
    }
}
