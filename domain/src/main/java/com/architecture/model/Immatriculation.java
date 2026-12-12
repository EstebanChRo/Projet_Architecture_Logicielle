package com.architecture.model;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Immatriculation d'un véhicule au format SIV (AB-123-CD). Identifie le véhicule.
 * <p>
 * La saisie est normalisée : majuscules, espaces et tirets acceptés ou absents
 * ("ab 123 cd", "AB123CD"), puis stockée sous la forme canonique AB-123-CD.
 */
public record Immatriculation(String valeur) {

    /** Lettres I, O et U exclues ; le bloc 000 n'est pas attribué. */
    private static final Pattern FORMAT_SIV =
            Pattern.compile("^[A-HJ-NP-TV-Z]{2}-(?!000)\\d{3}-[A-HJ-NP-TV-Z]{2}$");
    private static final Pattern SEPARATEURS = Pattern.compile("[\\s-]");

    /**
     * @throws IllegalArgumentException si la valeur est absente, vide ou ne respecte pas le format SIV
     */
    public Immatriculation {
        String normalisee = SEPARATEURS
                .matcher(ValidationTexte.obligatoire(valeur, "L'immatriculation est obligatoire"))
                .replaceAll("")
                .toUpperCase(Locale.ROOT);
        if (normalisee.length() == 7) {
            normalisee = normalisee.substring(0, 2) + "-" + normalisee.substring(2, 5) + "-" + normalisee.substring(5);
        }
        if (!FORMAT_SIV.matcher(normalisee).matches()) {
            throw new IllegalArgumentException("Format d'immatriculation invalide (attendu AB-123-CD) : " + valeur);
        }
        valeur = normalisee;
    }

    @Override
    public String toString() {
        return valeur;
    }
}
