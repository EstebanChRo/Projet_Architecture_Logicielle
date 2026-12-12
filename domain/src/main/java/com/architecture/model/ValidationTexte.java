package com.architecture.model;

final class ValidationTexte {
    private ValidationTexte() {
    }

    static String obligatoire(String valeur, String message) {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return valeur.trim();
    }
}
