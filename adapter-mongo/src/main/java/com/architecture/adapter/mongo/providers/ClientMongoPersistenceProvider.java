package com.architecture.adapter.mongo.providers;

import com.architecture.adapter.mongo.entities.ClientEntity;
import com.architecture.adapter.mongo.mapper.ClientEntityMapper;
import com.architecture.adapter.mongo.repositories.ClientMongoRepository;
import com.architecture.model.Client;
import com.architecture.model.ClientId;
import com.architecture.model.NumPermis;
import com.architecture.port.out.ClientPersistenceProvider;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class ClientMongoPersistenceProvider implements ClientPersistenceProvider {
    private final ClientMongoRepository repository;

    public ClientMongoPersistenceProvider(ClientMongoRepository repository) {
        this.repository = repository;
    }

    @Override
    public Client save(Client client) {
        ClientEntity saved = repository.save(ClientEntityMapper.toDocument(client));
        return ClientEntityMapper.toDomain(saved);
    }

    @Override
    public Optional<Client> findById(ClientId id) {
        return repository.findById(id.toString()).map(ClientEntityMapper::toDomain);
    }

    @Override
    public List<Client> findAll() {
        return repository.findAll().stream().map(ClientEntityMapper::toDomain).toList();
    }

    @Override
    public Optional<Client> findByIdentity(String nom, String prenom, LocalDate dateNaissance) {
        return repository.findByNomAndPrenomAndDateNaissance(nom, prenom, dateNaissance.toString())
                .map(ClientEntityMapper::toDomain);
    }

    @Override
    public Optional<Client> findByNumPermis(NumPermis numPermis) {
        return repository.findByNumPermis(numPermis.toString()).map(ClientEntityMapper::toDomain);
    }

    @Override
    public void deleteById(ClientId id) {
        repository.deleteById(id.toString());
    }
}
