package com.architecture.validation.contrat;

import com.architecture.exception.ChevauchementLocationException;
import com.architecture.model.Contrat;
import com.architecture.model.StatutContrat;
import com.architecture.validation.EtapeValidation;

import java.time.LocalDate;

/**
 * Un véhicule n'a qu'un client sur une période : la réservation ne doit chevaucher aucun contrat actif
 * du même véhicule. Un contrat EN_RETARD occupe le véhicule jusqu'à aujourd'hui inclus.
 */
public class AbsenceChevauchementEtape extends EtapeValidation<DemandeReservation> {

    @Override
    protected void verifier(DemandeReservation demande) {
        Contrat contrat = demande.contrat();
        if (!contrat.bloqueLeVehicule()) {
            return;
        }
        for (Contrat existant : demande.contratsDuVehicule()) {
            if (estMemeEnregistrement(contrat, existant)
                    || !existant.bloqueLeVehicule()
                    || !contrat.getVehiculeId().equals(existant.getVehiculeId())) {
                continue;
            }
            if (contrat.chevauche(existant.getDateDebut(), finOccupation(existant, demande.aujourdhui()))) {
                throw new ChevauchementLocationException(
                        "Une location active existe déjà pour ce véhicule sur cette période");
            }
        }
    }

    private LocalDate finOccupation(Contrat existant, LocalDate aujourdhui) {
        return existant.getStatutContrat() == StatutContrat.EN_RETARD && aujourdhui.isAfter(existant.getDateFin())
                ? aujourdhui
                : existant.getDateFin();
    }

    private boolean estMemeEnregistrement(Contrat contrat, Contrat existant) {
        return contrat == existant || contrat.getId().equals(existant.getId());
    }
}
