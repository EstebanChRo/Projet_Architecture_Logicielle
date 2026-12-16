package com.architecture.validation.contrat;

import com.architecture.exception.ClientMineurException;
import com.architecture.validation.EtapeValidation;

import java.time.Period;

/**
 * Le client doit être majeur le jour de la réservation : c'est ce jour-là qu'il s'engage, et un mineur ne
 * peut pas conclure seul un contrat de location. La date de début n'étant jamais dans le passé, un client
 * majeur à la réservation l'est aussi au début de la location.
 * <p>
 * L'âge est compté en années révolues : un client né un 29 février devient majeur le 1er mars.
 */
public class ClientMajeurEtape extends EtapeValidation<DemandeReservation> {
    static final int AGE_MAJORITE = 18;

    @Override
    protected void verifier(DemandeReservation demande) {
        int age = Period.between(demande.client().getDateNaissance(), demande.aujourdhui()).getYears();
        if (age < AGE_MAJORITE) {
            throw new ClientMineurException("Le client doit être majeur pour réserver un véhicule");
        }
    }
}
