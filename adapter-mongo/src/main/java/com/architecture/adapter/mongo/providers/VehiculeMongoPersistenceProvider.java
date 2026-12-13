package com.architecture.adapter.mongo.providers;

import com.architecture.adapter.mongo.entities.VehiculeEntity;
import com.architecture.adapter.mongo.mapper.VehiculeEntityMapper;
import com.architecture.adapter.mongo.repositories.VehiculeMongoRepository;
import com.architecture.model.Immatriculation;
import com.architecture.model.Vehicule;
import com.architecture.port.out.VehiculePersistenceProvider;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class VehiculeMongoPersistenceProvider implements VehiculePersistenceProvider {
    private final VehiculeMongoRepository repository;

    public VehiculeMongoPersistenceProvider(VehiculeMongoRepository repository) {
        this.repository = repository;
    }

    @Override
    public Vehicule save(Vehicule vehicule) {
        VehiculeEntity saved = repository.save(VehiculeEntityMapper.toDocument(vehicule));
        return VehiculeEntityMapper.toDomain(saved);
    }

    @Override
    public Optional<Vehicule> findByImmatriculation(Immatriculation immatriculation) {
        return repository.findById(immatriculation.toString()).map(VehiculeEntityMapper::toDomain);
    }

    @Override
    public List<Vehicule> findAll() {
        return repository.findAll().stream().map(VehiculeEntityMapper::toDomain).toList();
    }

    @Override
    public void deleteByImmatriculation(Immatriculation immatriculation) {
        repository.deleteById(immatriculation.toString());
    }
}
