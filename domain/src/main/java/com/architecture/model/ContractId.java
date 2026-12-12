package com.architecture.model;

import java.util.UUID;

/**
 * Identifiant technique d'un contrat, généré par le domaine.
 */
public record ContractId(UUID valeur) {

    public ContractId {
        if (valeur == null) {
            throw new IllegalArgumentException("L'identifiant contrat est obligatoire");
        }
    }

    public static ContractId generate() {
        return new ContractId(UUID.randomUUID());
    }

    /**
     * @throws IllegalArgumentException si la valeur est absente ou n'est pas un UUID valide
     */
    public static ContractId fromString(String valeur) {
        String texte = ValidationTexte.obligatoire(valeur, "L'identifiant contrat est obligatoire");
        return new ContractId(UUID.fromString(texte));
    }

    @Override
    public String toString() {
        return valeur.toString();
    }
}
