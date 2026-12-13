package com.architecture.rest.contrat.dto;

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
        @NotNull UUID clientId,
        @NotBlank @Size(max = 20) String immatriculation,
        @NotNull LocalDate dateDebut,
        @NotNull LocalDate dateFin) {
}
