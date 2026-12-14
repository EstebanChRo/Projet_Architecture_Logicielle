package com.architecture.rest.contrat.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Corps de requête pour la réservation et la mise à jour complète (PUT) d'un contrat.
 * La cohérence de la période (fin &gt;= début) et les règles de chevauchement sont vérifiées
 * par le domaine. Le statut n'est pas saisissable : il évolue par les actions dédiées.
 */
public record ContratRequest(
        @Schema(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @NotNull UUID clientId,
        @Schema(example = "AB-123-CD", description = "Format SIV, normalisé en majuscules")
        @NotBlank @Size(max = 20) String immatriculation,
        @Schema(example = "2027-01-10", description = "Ne peut pas être antérieure à aujourd'hui")
        @NotNull LocalDate dateDebut,
        @Schema(example = "2027-01-15", description = "Incluse")
        @NotNull LocalDate dateFin) {
}
