package com.architecture.validation.contrat;

import com.architecture.validation.EtapeValidation;

/**
 * Une réservation ne commence pas dans le passé.
 */
public class DateDebutNonPasseeEtape extends EtapeValidation<DemandeReservation> {

    @Override
    protected void verifier(DemandeReservation demande) {
        if (demande.contrat().getDateDebut().isBefore(demande.aujourdhui())) {
            throw new IllegalArgumentException(
                    "La date de début du contrat ne peut pas être antérieure à aujourd'hui");
        }
    }
}
