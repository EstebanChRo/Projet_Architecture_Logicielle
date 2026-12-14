package com.architecture.rest.vehicule.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Corps de requête pour la mise à jour complète (PUT) d'un véhicule.
 * L'immatriculation, identifiant du véhicule, est portée par l'URI et n'est pas modifiable.
 * Le statut ne change que par les actions dédiées (panne, réparation, contrats).
 */
public record VehiculeUpdateRequest(
        @Schema(example = "Peugeot")
        @NotBlank @Size(max = 100) String marque,
        @Schema(example = "208")
        @NotBlank @Size(max = 100) String modele,
        @Schema(example = "Hybride")
        @NotBlank @Size(max = 100) String motorisation,
        @Schema(example = "Gris")
        @NotBlank @Size(max = 50) String couleur,
        @Schema(example = "2024-01-10", description = "Ne peut pas être dans le futur")
        @NotNull LocalDate dateAcquisition) {
}
