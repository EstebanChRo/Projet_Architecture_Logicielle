package com.architecture.validation;

import com.architecture.exception.ChevauchementLocationException;
import com.architecture.model.Contrat;
import com.architecture.model.StatutContrat;
import com.architecture.model.Vehicule;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

public class ContratValidator {
    private final VehiculeValidator vehiculeValidator;

    public ContratValidator(VehiculeValidator vehiculeValidator) {
        this.vehiculeValidator = Objects.requireNonNull(
                vehiculeValidator, "Le validateur de véhicule est obligatoire");
    }

    public void validerCreation(
            Contrat contrat,
            Vehicule vehicule,
            Optional<Contrat> contratExistant,
            LocalDate dateActuelle) {
        Objects.requireNonNull(contrat, "Le contrat à valider est obligatoire");
        Objects.requireNonNull(vehicule, "Le véhicule du contrat est obligatoire");
        Objects.requireNonNull(contratExistant, "Le candidat contrat existant est obligatoire");
        Objects.requireNonNull(dateActuelle, "La date de référence est obligatoire");
        if (!contrat.getVehiculeId().equals(vehicule.getImmatriculation())) {
            throw new IllegalArgumentException("Le véhicule fourni ne correspond pas au contrat");
        }
        vehiculeValidator.validerLouable(vehicule);
        contratExistant.ifPresent(existant -> validerAbsenceChevauchement(contrat, existant, dateActuelle));
    }

    public void validerAbsenceChevauchement(
            Contrat contrat, Contrat existant, LocalDate dateActuelle) {
        Objects.requireNonNull(contrat, "Le contrat à valider est obligatoire");
        Objects.requireNonNull(existant, "Le contrat existant est obligatoire");
        Objects.requireNonNull(dateActuelle, "La date de référence est obligatoire");
        if (!contrat.bloqueLeVehicule()) {
            return;
        }

        if (estMemeEnregistrement(contrat, existant)
                || !existant.bloqueLeVehicule()
                || !memeVehicule(contrat, existant)) {
            return;
        }

        LocalDate finOccupation = existant.getStatutContrat() == StatutContrat.EN_RETARD
                && dateActuelle.isAfter(existant.getDateFin())
                ? dateActuelle
                : existant.getDateFin();
        if (contrat.chevauche(existant.getDateDebut(), finOccupation)) {
            throw new ChevauchementLocationException(
                    "Une location active existe déjà pour ce véhicule sur cette période");
        }
    }

    private boolean memeVehicule(Contrat premier, Contrat second) {
        return premier.getVehiculeId().equals(second.getVehiculeId());
    }

    private boolean estMemeEnregistrement(Contrat contrat, Contrat existant) {
        return contrat == existant || contrat.getId().equals(existant.getId());
    }
}
