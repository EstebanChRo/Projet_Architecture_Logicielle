package com.architecture.validation.contrat;

import com.architecture.validation.EtapeValidation;
import com.architecture.validation.VehiculeValidator;

import java.util.Objects;

/**
 * Un véhicule en panne ne se réserve pas. La règle appartient au véhicule : l'étape la délègue à
 * {@link VehiculeValidator}, pour qu'elle reste écrite à un seul endroit.
 */
public class VehiculeLouableEtape extends EtapeValidation<DemandeReservation> {
    private final VehiculeValidator vehiculeValidator;

    public VehiculeLouableEtape(VehiculeValidator vehiculeValidator) {
        this.vehiculeValidator = Objects.requireNonNull(
                vehiculeValidator, "Le validateur de véhicule est obligatoire");
    }

    @Override
    protected void verifier(DemandeReservation demande) {
        vehiculeValidator.validerLouable(demande.vehicule());
    }
}
