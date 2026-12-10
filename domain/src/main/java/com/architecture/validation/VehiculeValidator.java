package com.architecture.validation;

import com.architecture.model.Vehicule;

import java.util.Collection;
import java.util.Objects;

public class VehiculeValidator {

    public void validerUniciteImmatriculation(Vehicule vehicule, Collection<Vehicule> vehiculesExistants) {
        Objects.requireNonNull(vehicule, "Le véhicule à valider est obligatoire");
        Objects.requireNonNull(vehiculesExistants, "La liste des véhicules est obligatoire");

        for (Vehicule existant : vehiculesExistants) {
            Objects.requireNonNull(existant, "La liste des véhicules ne peut pas contenir null");
            if (vehicule != existant
                    && vehicule.getImmatriculation().equalsIgnoreCase(existant.getImmatriculation())) {
                throw new IllegalStateException("Un véhicule avec cette immatriculation existe déjà");
            }
        }
    }

    public void validerLouable(Vehicule vehicule) {
        Objects.requireNonNull(vehicule, "Le véhicule à valider est obligatoire");
        if (!vehicule.peutEtreLoue()) {
            throw new IllegalStateException("Impossible de louer ou réserver un véhicule en panne");
        }
    }
}
