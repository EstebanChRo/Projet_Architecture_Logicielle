package com.architecture.rest.client.dto;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Représentation HTTP d'un client.
 */
public record ClientResponse(
        UUID id,
        String nom,
        String prenom,
        LocalDate dateNaissance,
        String numPermis,
        String adresse) {
}
