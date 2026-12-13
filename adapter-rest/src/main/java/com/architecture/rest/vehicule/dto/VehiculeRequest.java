package com.architecture.rest.vehicule.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Corps de requête pour l'ajout d'un véhicule au parc.
 * Le format SIV de l'immatriculation est vérifié (et normalisé) par le domaine.
 * Le statut n'est pas saisissable : un nouveau véhicule est DISPONIBLE.
 */
public record VehiculeRequest(
        @NotBlank @Size(max = 20) String immatriculation,
        @NotBlank @Size(max = 100) String marque,
        @NotBlank @Size(max = 100) String modele,
        @NotBlank @Size(max = 100) String motorisation,
        @NotBlank @Size(max = 50) String couleur,
        @NotNull @PastOrPresent LocalDate dateAcquisition) {
}
