package com.architecture.rest.client.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Corps de requête pour la création et la mise à jour complète (PUT) d'un client.
 * <p>
 * Seule la validation syntaxique est faite ici ; les règles métier (unicité, format du permis,
 * date de naissance non future, évaluée avec l'horloge du domaine...)
 * restent dans le domaine.
 */
public record ClientRequest(
        @Schema(example = "Dupont")
        @NotBlank @Size(max = 100) String nom,
        @Schema(example = "Jeanne")
        @NotBlank @Size(max = 100) String prenom,
        @Schema(example = "1990-04-12", description = "Ne peut pas être dans le futur")
        @NotNull LocalDate dateNaissance,
        @Schema(example = "12AB34567", description = "Normalisé en majuscules")
        @NotBlank @Size(max = 50) String numPermis,
        @Schema(example = "1 rue de la Paix, 75002 Paris")
        @NotBlank @Size(max = 255) String adresse) {
}
