package com.architecture.model;

public enum StatutContrat {
    EN_ATTENTE("En attente"),
    EN_COURS("En cours"),
    TERMINE("Terminé"),
    EN_RETARD("En retard"),
    ANNULE("Annulé");

    private final String statut;

    StatutContrat(String statut) {
        this.statut = statut;
    }

    public String getStatut() {
        return statut;
    }
}
