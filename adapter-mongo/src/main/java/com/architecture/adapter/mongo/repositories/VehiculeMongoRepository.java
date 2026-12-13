package com.architecture.adapter.mongo.repositories;

import com.architecture.adapter.mongo.entities.VehiculeEntity;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface VehiculeMongoRepository extends MongoRepository<VehiculeEntity, String> {
}
