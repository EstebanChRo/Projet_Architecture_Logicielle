package com.architecture.model;

import java.util.Locale;

/**
 * Numéro de permis de conduire d'un client, normalisé en majuscules.
 */
public record NumPermis(String valeur) {

    /**
     * @throws IllegalArgumentException si la valeur est absente ou vide
     */
    public NumPermis {
        valeur = ValidationTexte.obligatoire(valeur, "Le numéro de permis est obligatoire").toUpperCase(Locale.ROOT);
    }

    @Override
    public String toString() {
        return valeur;
    }
}
