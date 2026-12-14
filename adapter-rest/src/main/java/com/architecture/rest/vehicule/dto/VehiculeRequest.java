package com.architecture.rest.vehicule.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Corps de requête pour l'ajout d'un véhicule au parc.
 * Le format SIV de l'immatriculation est vérifié (et normalisé) par le domaine.
 * Le statut n'est pas saisissable : un nouveau véhicule est DISPONIBLE.
 */
public record VehiculeRequest(
        @Schema(example = "AB-123-CD", description = "Format SIV, normalisé en majuscules")
        @NotBlank @Size(max = 20) String immatriculation,
        @Schema(example = "Peugeot")
        @NotBlank @Size(max = 100) String marque,
        @Schema(example = "208")
        @NotBlank @Size(max = 100) String modele,
        @Schema(example = "Essence")
        @NotBlank @Size(max = 100) String motorisation,
        @Schema(example = "Bleu")
        @NotBlank @Size(max = 50) String couleur,
        @Schema(example = "2024-01-10", description = "Ne peut pas être dans le futur")
        @NotNull LocalDate dateAcquisition) {
}
