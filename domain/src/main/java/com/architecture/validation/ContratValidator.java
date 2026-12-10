package com.architecture.validation;

import com.architecture.model.Contrat;
import com.architecture.model.StatutContrat;
import com.architecture.model.StatutVehicule;
import com.architecture.model.Vehicule;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

public class ContratValidator {
    private final VehiculeValidator vehiculeValidator = new VehiculeValidator();

    public void validerCreation(Contrat contrat, Vehicule vehicule, Collection<Contrat> contratsExistants) {
        Objects.requireNonNull(contrat, "Le contrat à valider est obligatoire");
        Objects.requireNonNull(vehicule, "Le véhicule du contrat est obligatoire");
        if (!contrat.getVehiculeId().equalsIgnoreCase(vehicule.getImmatriculation())) {
            throw new IllegalArgumentException("Le véhicule fourni ne correspond pas au contrat");
        }
        vehiculeValidator.validerLouable(vehicule);
        validerAbsenceChevauchement(contrat, contratsExistants);
    }

    public void validerAbsenceChevauchement(Contrat contrat, Collection<Contrat> contratsExistants) {
        Objects.requireNonNull(contrat, "Le contrat à valider est obligatoire");
        Objects.requireNonNull(contratsExistants, "La liste des contrats est obligatoire");
        if (!contrat.bloqueLeVehicule()) {
            return;
        }

        for (Contrat existant : contratsExistants) {
            Objects.requireNonNull(existant, "La liste des contrats ne peut pas contenir null");
            if (estMemeEnregistrement(contrat, existant)
                    || !existant.bloqueLeVehicule()
                    || !memeVehicule(contrat, existant)) {
                continue;
            }
            if (existant.getStatutContrat() == StatutContrat.EN_RETARD
                    || contrat.chevauche(existant.getDateDebut(), existant.getDateFin())) {
                throw new IllegalStateException("Une location active existe déjà pour ce véhicule sur cette période");
            }
        }
    }

    public List<Contrat> traiterPanneVehicule(Vehicule vehicule, Collection<Contrat> contrats) {
        Objects.requireNonNull(vehicule, "Le véhicule est obligatoire");
        Objects.requireNonNull(contrats, "La liste des contrats est obligatoire");
        if (vehicule.getStatut() != StatutVehicule.EN_PANNE) {
            throw new IllegalStateException("Le véhicule doit être EN_PANNE pour traiter ses contrats");
        }

        List<Contrat> contratsActifsAlerte = new ArrayList<>();
        for (Contrat contrat : contrats) {
            Objects.requireNonNull(contrat, "La liste des contrats ne peut pas contenir null");
            if (!contrat.getVehiculeId().equalsIgnoreCase(vehicule.getImmatriculation())) {
                continue;
            }
            if (contrat.getStatutContrat() == StatutContrat.EN_ATTENTE) {
                contrat.annuler();
            } else if (contrat.getStatutContrat() == StatutContrat.EN_COURS
                    || contrat.getStatutContrat() == StatutContrat.EN_RETARD) {
                contratsActifsAlerte.add(contrat);
            }
        }
        return List.copyOf(contratsActifsAlerte);
    }

    public List<Contrat> traiterRetards(Collection<Contrat> contrats, LocalDate dateActuelle) {
        Objects.requireNonNull(contrats, "La liste des contrats est obligatoire");
        Objects.requireNonNull(dateActuelle, "La date de référence est obligatoire");

        List<Contrat> contratsEnRetard = new ArrayList<>();
        for (Contrat contrat : contrats) {
            Objects.requireNonNull(contrat, "La liste des contrats ne peut pas contenir null");
            contrat.marquerEnRetard(dateActuelle);
            if (contrat.getStatutContrat() == StatutContrat.EN_RETARD) {
                contratsEnRetard.add(contrat);
            }
        }

        List<Contrat> contratsAnnules = new ArrayList<>();
        for (Contrat contratEnRetard : contratsEnRetard) {
            for (Contrat suivant : contrats) {
                if (suivant.getStatutContrat() == StatutContrat.EN_ATTENTE
                        && memeVehicule(contratEnRetard, suivant)
                        && !suivant.getDateDebut().isBefore(contratEnRetard.getDateFin())) {
                    suivant.annuler();
                    contratsAnnules.add(suivant);
                }
            }
        }
        return List.copyOf(contratsAnnules);
    }

    private boolean memeVehicule(Contrat premier, Contrat second) {
        return premier.getVehiculeId().equalsIgnoreCase(second.getVehiculeId());
    }

    private boolean estMemeEnregistrement(Contrat contrat, Contrat existant) {
        return contrat == existant
                || (contrat.getId() != null && contrat.getId().equals(existant.getId()));
    }
}
