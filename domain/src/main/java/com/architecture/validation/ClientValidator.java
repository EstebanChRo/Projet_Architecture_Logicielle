package com.architecture.validation;

import com.architecture.model.Client;

import java.util.Collection;
import java.util.Objects;

public class ClientValidator {

    public void validerUnicite(Client client, Collection<Client> clientsExistants) {
        Objects.requireNonNull(client, "Le client à valider est obligatoire");
        Objects.requireNonNull(clientsExistants, "La liste des clients est obligatoire");

        for (Client existant : clientsExistants) {
            Objects.requireNonNull(existant, "La liste des clients ne peut pas contenir null");
            if (estMemeEnregistrement(client, existant)) {
                continue;
            }
            if (client.aMemeIdentite(existant)) {
                throw new IllegalStateException("Un client avec cette identité existe déjà");
            }
            if (client.getNumPermis().equalsIgnoreCase(existant.getNumPermis())) {
                throw new IllegalStateException("Ce numéro de permis est déjà utilisé par un autre client");
            }
        }
    }

    private boolean estMemeEnregistrement(Client client, Client existant) {
        return client == existant
                || (client.getId() != null && client.getId().equals(existant.getId()));
    }
}
