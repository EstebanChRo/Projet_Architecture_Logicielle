package com.architecture.adapter.mongo.providers;

import com.architecture.adapter.mongo.entities.ContratEntity;
import com.architecture.adapter.mongo.mapper.ContratEntityMapper;
import com.architecture.adapter.mongo.repositories.ContratMongoRepository;
import com.architecture.model.ContractId;
import com.architecture.model.Contrat;
import com.architecture.model.Immatriculation;
import com.architecture.model.StatutContrat;
import com.architecture.port.out.ContratPersistenceProvider;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Adapter out MongoDB du port {@link ContratPersistenceProvider}.
 * <p>
 * Pattern Adapter (GoF) : implémente l'interface attendue par le domaine (la cible) en déléguant à
 * {@link ContratMongoRepository} (l'adapté), et traduit les objets ({@code Contrat} / {@code ContratEntity}).
 */
@Repository
public class ContratMongoPersistenceProvider implements ContratPersistenceProvider {
    private final ContratMongoRepository repository;

    public ContratMongoPersistenceProvider(ContratMongoRepository repository) {
        this.repository = repository;
    }

    @Override
    public Contrat save(Contrat contrat) {
        ContratEntity saved = repository.save(ContratEntityMapper.toDocument(contrat));
        return ContratEntityMapper.toDomain(saved);
    }

    @Override
    public Optional<Contrat> findById(ContractId id) {
        return repository.findById(id.toString()).map(ContratEntityMapper::toDomain);
    }

    @Override
    public List<Contrat> findAll() {
        return repository.findAll().stream().map(ContratEntityMapper::toDomain).toList();
    }

    @Override
    public List<Contrat> findByVehiculeId(Immatriculation immatriculation) {
        return repository.findByVehiculeId(immatriculation.toString()).stream()
                .map(ContratEntityMapper::toDomain)
                .toList();
    }

    @Override
    public List<Contrat> findByStatut(StatutContrat statut) {
        return repository.findByStatut(statut.name()).stream()
                .map(ContratEntityMapper::toDomain)
                .toList();
    }

    @Override
    public void deleteById(ContractId id) {
        repository.deleteById(id.toString());
    }
}
