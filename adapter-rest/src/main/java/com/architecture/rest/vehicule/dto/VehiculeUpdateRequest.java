package com.architecture.rest.vehicule.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Corps de requête pour la mise à jour complète (PUT) d'un véhicule.
 * L'immatriculation, identifiant du véhicule, est portée par l'URI et n'est pas modifiable.
 * Le statut ne change que par les actions dédiées (panne, réparation, contrats).
 */
public record VehiculeUpdateRequest(
        @NotBlank @Size(max = 100) String marque,
        @NotBlank @Size(max = 100) String modele,
        @NotBlank @Size(max = 100) String motorisation,
        @NotBlank @Size(max = 50) String couleur,
        @NotNull @PastOrPresent LocalDate dateAcquisition) {
}
