package com.architecture.adapter.mongo.repositories;

import com.architecture.adapter.mongo.entities.ContratEntity;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ContratMongoRepository extends MongoRepository<ContratEntity, String> {
    List<ContratEntity> findByVehiculeId(String vehiculeId);

    List<ContratEntity> findByStatut(String statut);
}
