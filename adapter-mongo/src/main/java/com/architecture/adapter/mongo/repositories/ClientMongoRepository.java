package com.architecture.adapter.mongo.repositories;

import com.architecture.adapter.mongo.entities.ClientEntity;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface ClientMongoRepository extends MongoRepository<ClientEntity, String> {
    @Query(collation = "{'locale': 'fr', 'strength': 2}")
    Optional<ClientEntity> findByNomAndPrenomAndDateNaissance(
            String nom, String prenom, String dateNaissance);

    Optional<ClientEntity> findByNumPermis(String numPermis);
}
