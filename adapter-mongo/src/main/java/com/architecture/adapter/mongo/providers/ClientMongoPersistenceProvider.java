package com.architecture.adapter.mongo.providers;

import com.architecture.adapter.mongo.entities.ClientEntity;
import com.architecture.adapter.mongo.mapper.ClientEntityMapper;
import com.architecture.adapter.mongo.repositories.ClientMongoRepository;
import com.architecture.model.Client;
import com.architecture.model.ClientId;
import com.architecture.model.NumPermis;
import com.architecture.exception.ClientDejaExistantException;
import com.architecture.exception.PermisDejaUtiliseException;
import com.architecture.port.out.ClientPersistenceProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Adapter out MongoDB du port {@link ClientPersistenceProvider}.
 * <p>
 * Pattern Adapter (GoF) : implémente l'interface attendue par le domaine (la cible) en déléguant à
 * {@link ClientMongoRepository} (l'adapté). Il traduit les objets ({@code Client} / {@code ClientEntity})
 * et les erreurs : une violation d'index unique devient {@code PermisDejaUtiliseException} ou
 * {@code ClientDejaExistantException}.
 */
@Repository
public class ClientMongoPersistenceProvider implements ClientPersistenceProvider {
    private final ClientMongoRepository repository;

    public ClientMongoPersistenceProvider(ClientMongoRepository repository) {
        this.repository = repository;
    }

    @Override
    public Client save(Client client) {
        try {
            ClientEntity saved = repository.save(ClientEntityMapper.toDocument(client));
            return ClientEntityMapper.toDomain(saved);
        } catch (DuplicateKeyException exception) {
            if (violatesIndex(exception, "numPermis")) {
                throw new PermisDejaUtiliseException(
                        "Le numéro de permis est déjà utilisé", exception);
            }
            if (violatesIndex(exception, "identite")) {
                throw new ClientDejaExistantException(
                        "Un client avec cette identité existe déjà", exception);
            }
            throw exception;
        }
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

    private static boolean violatesIndex(DuplicateKeyException exception, String indexName) {
        String indexMarker = "index: " + indexName;
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            String message = cause.getMessage();
            if (message != null && message.contains(indexMarker)) {
                return true;
            }
        }
        return false;
    }
}
