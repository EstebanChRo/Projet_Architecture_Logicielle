package com.architecture.validation.contrat;

import com.architecture.model.Client;
import com.architecture.model.Contrat;
import com.architecture.model.Vehicule;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Ce que la chaîne de validation d'une réservation examine : une étape ne reçoit qu'un objet, il regroupe
 * donc tout ce dont les règles ont besoin.
 *
 * @param contrat            le contrat à créer ou sa version modifiée
 * @param client             le client du contrat
 * @param vehicule           le véhicule réservé
 * @param contratsDuVehicule les contrats déjà enregistrés pour ce véhicule, lus après son verrouillage
 * @param aujourdhui         la date du jour, donnée par l'horloge du domaine
 */
public record DemandeReservation(
        Contrat contrat, Client client, Vehicule vehicule, List<Contrat> contratsDuVehicule, LocalDate aujourdhui) {

    public DemandeReservation {
        Objects.requireNonNull(contrat, "Le contrat à valider est obligatoire");
        Objects.requireNonNull(client, "Le client du contrat est obligatoire");
        Objects.requireNonNull(vehicule, "Le véhicule du contrat est obligatoire");
        Objects.requireNonNull(contratsDuVehicule, "Les contrats du véhicule sont obligatoires");
        Objects.requireNonNull(aujourdhui, "La date de référence est obligatoire");
        if (!contrat.getClientId().equals(client.getId())) {
            throw new IllegalArgumentException("Le client fourni ne correspond pas au contrat");
        }
        if (!contrat.getVehiculeId().equals(vehicule.getImmatriculation())) {
            throw new IllegalArgumentException("Le véhicule fourni ne correspond pas au contrat");
        }
        contratsDuVehicule = List.copyOf(contratsDuVehicule);
    }
}
