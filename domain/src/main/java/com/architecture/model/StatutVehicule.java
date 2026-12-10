package com.architecture.model;

public enum StatutVehicule {
    DISPONIBLE("Disponible"),
    EN_LOCATION("En location"),
    EN_PANNE("En panne");  

    private final String statut;

    StatutVehicule(String statut) {
        this.statut = statut;
    }

    public String getStatut() {
        return statut;
    }
}
