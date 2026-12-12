package com.architecture.event;

import com.architecture.model.Immatriculation;
import com.architecture.model.StatutVehicule;

import java.time.Instant;

/**
 * Événement métier : un véhicule vient d'être déclaré en panne.
 * <p>
 * Record Java pur, sans dépendance à Spring (il n'étend pas ApplicationEvent) :
 * le domaine reste indépendant, et le bus d'événements Spring peut tout de même le transporter.
 *
 * @param immatriculation  véhicule concerné
 * @param statutPrecedent  statut du véhicule avant la panne : s'il était EN_LOCATION,
 *                         un contrat EN_COURS est impacté et peut nécessiter une alerte
 * @param dateDeclaration  instant de la déclaration, fourni par l'horloge du domaine
 */
public record VehiculeEnPanneEvent(
        Immatriculation immatriculation,
        StatutVehicule statutPrecedent,
        Instant dateDeclaration) {

    /**
     * @throws IllegalArgumentException si un des champs est absent
     */
    public VehiculeEnPanneEvent {
        if (immatriculation == null) {
            throw new IllegalArgumentException("L'immatriculation du véhicule en panne est obligatoire");
        }
        if (statutPrecedent == null) {
            throw new IllegalArgumentException("Le statut précédent du véhicule est obligatoire");
        }
        if (dateDeclaration == null) {
            throw new IllegalArgumentException("La date de déclaration de la panne est obligatoire");
        }
    }

    /** @return vrai si le véhicule était en location : un contrat EN_COURS est impacté. */
    public boolean impacteUneLocationEnCours() {
        return statutPrecedent == StatutVehicule.EN_LOCATION;
    }
}
