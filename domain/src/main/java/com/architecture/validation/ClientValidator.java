package com.architecture.validation;

import com.architecture.exception.ClientDejaExistantException;
import com.architecture.exception.PermisDejaUtiliseException;
import com.architecture.model.Client;

import java.util.Objects;
import java.util.Optional;

public class ClientValidator {

    public void validerUnicite(
            Client client, Optional<Client> memeIdentite, Optional<Client> memeNumeroPermis) {
        Objects.requireNonNull(client, "Le client à valider est obligatoire");
        Objects.requireNonNull(memeIdentite, "Le résultat de recherche par identité est obligatoire");
        Objects.requireNonNull(memeNumeroPermis, "Le résultat de recherche par permis est obligatoire");

        memeIdentite.filter(existant -> !estMemeEnregistrement(client, existant))
                .filter(client::aMemeIdentite)
                .ifPresent(existant -> {
            throw new ClientDejaExistantException("Un client avec cette identité existe déjà");
                });
        memeNumeroPermis.filter(existant -> !estMemeEnregistrement(client, existant))
                .filter(existant -> client.getNumPermis().equalsIgnoreCase(existant.getNumPermis()))
                .ifPresent(existant -> {
            throw new PermisDejaUtiliseException("Ce numéro de permis est déjà utilisé par un autre client");
                });
    }

    private boolean estMemeEnregistrement(Client client, Client existant) {
        return client == existant
                || client.getId().equals(existant.getId());
    }
}
