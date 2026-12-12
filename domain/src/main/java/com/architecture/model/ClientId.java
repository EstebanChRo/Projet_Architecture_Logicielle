package com.architecture.model;

import java.util.UUID;

/**
 * Identifiant technique d'un client, généré par le domaine.
 */
public record ClientId(UUID valeur) {

    public ClientId {
        if (valeur == null) {
            throw new IllegalArgumentException("L'identifiant client est obligatoire");
        }
    }

    public static ClientId generate() {
        return new ClientId(UUID.randomUUID());
    }

    /**
     * @throws IllegalArgumentException si la valeur est absente ou n'est pas un UUID valide
     */
    public static ClientId fromString(String valeur) {
        String texte = ValidationTexte.obligatoire(valeur, "L'identifiant client est obligatoire");
        return new ClientId(UUID.fromString(texte));
    }

    @Override
    public String toString() {
        return valeur.toString();
    }
}
