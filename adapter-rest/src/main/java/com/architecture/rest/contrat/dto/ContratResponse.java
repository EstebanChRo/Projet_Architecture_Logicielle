package com.architecture.rest.contrat.dto;

import com.architecture.model.StatutContrat;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Représentation HTTP d'un contrat de location.
 */
public record ContratResponse(
        UUID id,
        UUID clientId,
        String immatriculation,
        LocalDate dateDebut,
        LocalDate dateFin,
        StatutContrat statut) {
}
