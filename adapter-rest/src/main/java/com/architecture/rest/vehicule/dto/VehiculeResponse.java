package com.architecture.rest.vehicule.dto;

import com.architecture.model.StatutVehicule;

import java.time.LocalDate;

/**
 * Représentation HTTP d'un véhicule.
 */
public record VehiculeResponse(
        String immatriculation,
        String marque,
        String modele,
        String motorisation,
        String couleur,
        LocalDate dateAcquisition,
        StatutVehicule statut) {
}
