package com.architecture.port.out;

import com.architecture.model.Client;
import com.architecture.model.ClientId;
import com.architecture.model.NumPermis;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Port out de persistance pour les clients.
 */
public interface ClientPersistenceProvider {

    /** Enregistre un nouveau client ou persiste ses modifications. */
    Client save(Client client);

    Optional<Client> findById(ClientId id);

    List<Client> findAll();

    Optional<Client> findByIdentity(String nom, String prenom, LocalDate dateNaissance);

    Optional<Client> findByNumPermis(NumPermis numPermis);

    void deleteById(ClientId id);
}
