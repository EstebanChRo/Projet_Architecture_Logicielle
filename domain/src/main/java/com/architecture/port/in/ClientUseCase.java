package com.architecture.port.in;
import com.architecture.exception.ClientDejaExistantException;
import com.architecture.exception.PermisDejaUtiliseException;
import com.architecture.exception.RessourceIntrouvableException;
import com.architecture.model.Client;
import com.architecture.model.ClientId;

import java.util.List;

/**
 * Port in : cas d'utilisation métier exposés pour la gestion des clients.
 */
public interface ClientUseCase {

    /**
     * Crée un nouveau client.
     *
     * @throws ClientDejaExistantException si un client avec la même identité existe déjà
     * @throws PermisDejaUtiliseException  si le numéro de permis est déjà utilisé
     */
    Client create(Client client);

    /**
     * @throws RessourceIntrouvableException si aucun client ne correspond à l'identifiant
     */
    Client read(ClientId id);

    List<Client> readAll();

    /**
     * Met à jour un client existant (identifié par son id).
     *
     * @throws RessourceIntrouvableException si le client n'existe pas
     * @throws ClientDejaExistantException   si la nouvelle identité est déjà prise
     * @throws com.architecture.exception.PermisDejaUtiliseException    si le nouveau numéro de permis est déjà utilisé
     */
    Client update(Client client);

    /**
     * @throws RessourceIntrouvableException si aucun client ne correspond à l'identifiant
     */
    void delete(ClientId id);
}
