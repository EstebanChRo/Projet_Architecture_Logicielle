package com.architecture.rest.client.dto;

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
        @NotBlank @Size(max = 100) String nom,
        @NotBlank @Size(max = 100) String prenom,
        @NotNull LocalDate dateNaissance,
        @NotBlank @Size(max = 50) String numPermis,
        @NotBlank @Size(max = 255) String adresse) {
}
