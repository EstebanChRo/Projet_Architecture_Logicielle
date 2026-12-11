package com.architecture.validation;

import com.architecture.exception.VehiculeDejaExistantException;
import com.architecture.exception.VehiculeEnPanneException;
import com.architecture.model.Vehicule;

import java.util.Objects;
import java.util.Optional;

public class VehiculeValidator {

    public void validerUniciteImmatriculation(Vehicule vehicule, Optional<Vehicule> vehiculeExistant) {
        Objects.requireNonNull(vehicule, "Le véhicule à valider est obligatoire");
        Objects.requireNonNull(vehiculeExistant, "Le résultat de recherche par immatriculation est obligatoire");

        vehiculeExistant
                .filter(existant -> vehicule != existant
                        && vehicule.getImmatriculation().equals(existant.getImmatriculation()))
                .ifPresent(existant -> {
                    throw new VehiculeDejaExistantException("Un véhicule avec cette immatriculation existe déjà");
                });
    }

    public void validerLouable(Vehicule vehicule) {
        Objects.requireNonNull(vehicule, "Le véhicule à valider est obligatoire");
        if (!vehicule.peutEtreLoue()) {
            throw new VehiculeEnPanneException("Impossible de louer ou réserver un véhicule en panne");
        }
    }
}
