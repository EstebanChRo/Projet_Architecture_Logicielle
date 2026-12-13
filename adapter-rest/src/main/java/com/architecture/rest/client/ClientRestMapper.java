package com.architecture.rest.client;

import com.architecture.model.Client;
import com.architecture.model.ClientId;
import com.architecture.model.NumPermis;
import com.architecture.rest.client.dto.ClientRequest;
import com.architecture.rest.client.dto.ClientResponse;

/**
 * Conversions entre les DTO REST et le modèle {@link Client} du domaine.
 * Les invariants (champs obligatoires, normalisation du permis) sont vérifiés par le domaine.
 */
final class ClientRestMapper {

    private ClientRestMapper() {
    }

    /** Construit un nouveau client : son identifiant est généré par le domaine. */
    static Client toNewDomain(ClientRequest request) {
        return toDomain(ClientId.generate(), request);
    }

    static Client toDomain(ClientId id, ClientRequest request) {
        return new Client(
                id,
                request.prenom(),
                request.nom(),
                request.dateNaissance(),
                new NumPermis(request.numPermis()),
                request.adresse());
    }

    static ClientResponse toResponse(Client client) {
        return new ClientResponse(
                client.getId().valeur(),
                client.getNom(),
                client.getPrenom(),
                client.getDateNaissance(),
                client.getNumPermis().valeur(),
                client.getAdresse());
    }
}
