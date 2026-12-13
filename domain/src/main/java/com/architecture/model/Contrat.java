package com.architecture.model;

import com.architecture.exception.ContratNonModifiableException;

import java.time.LocalDate;
import java.util.Objects;

public class Contrat {
    private final ContractId id;
    private final ClientId clientId;
    private final Immatriculation vehiculeId;
    private LocalDate dateDebut;
    private LocalDate dateFin;
    private StatutContrat statutContrat;

    public Contrat(ContractId id, ClientId clientId, Immatriculation vehiculeId, LocalDate dateDebut, LocalDate dateFin, StatutContrat statutContrat) {
        if (id == null) {
            throw new IllegalArgumentException("L'identifiant contrat est obligatoire");
        }
        if (clientId == null) {
            throw new IllegalArgumentException("L'identifiant client est obligatoire");
        }
        if (vehiculeId == null) {
            throw new IllegalArgumentException("L'identifiant véhicule est obligatoire");
        }
        this.id = id;
        this.clientId = clientId;
        this.vehiculeId = vehiculeId;
        validerPeriode(dateDebut, dateFin);
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.statutContrat = (statutContrat != null) ? statutContrat : StatutContrat.EN_ATTENTE;
    }

    // --- Règles temporelles et chevauchement ---

    public static void validerPeriode(LocalDate dateDebut, LocalDate dateFin) {
        if (dateDebut == null || dateFin == null) {
            throw new IllegalArgumentException("Les dates de début et de fin sont obligatoires");
        }
        if (dateFin.isBefore(dateDebut)) {
            throw new IllegalArgumentException("La date de fin ne peut pas être antérieure à la date de début");
        }
    }

    public boolean chevauche(LocalDate autreDebut, LocalDate autreFin) {
        validerPeriode(autreDebut, autreFin);
        return !this.dateDebut.isAfter(autreFin) && !this.dateFin.isBefore(autreDebut);
    }

    public boolean bloqueLeVehicule() {
        return this.statutContrat == StatutContrat.EN_ATTENTE
                || this.statutContrat == StatutContrat.EN_COURS
                || this.statutContrat == StatutContrat.EN_RETARD;
    }

    // --- Transitions d'état métier ---

    public void demarrer() {
        if (this.statutContrat != StatutContrat.EN_ATTENTE) {
            throw new ContratNonModifiableException("Seul un contrat EN_ATTENTE peut être démarré");
        }
        this.statutContrat = StatutContrat.EN_COURS;
    }

    public void terminer() {
        if (this.statutContrat != StatutContrat.EN_COURS && this.statutContrat != StatutContrat.EN_RETARD) {
            throw new ContratNonModifiableException("Seul un contrat EN_COURS ou EN_RETARD peut être terminé");
        }
        this.statutContrat = StatutContrat.TERMINE;
    }

    public void marquerEnRetard(LocalDate dateActuelle) {
        if (dateActuelle == null) {
            throw new IllegalArgumentException("La date de référence est obligatoire");
        }
        if (this.statutContrat == StatutContrat.EN_COURS && dateActuelle.isAfter(this.dateFin)) {
            this.statutContrat = StatutContrat.EN_RETARD;
        }
    }

    public void annuler() {
        if (this.statutContrat == StatutContrat.TERMINE) {
            throw new ContratNonModifiableException("Un contrat déjà TERMINE ne peut pas être annulé");
        }
        if (this.statutContrat == StatutContrat.EN_COURS || this.statutContrat == StatutContrat.EN_RETARD) {
            throw new ContratNonModifiableException(
                    "Un contrat en cours ou en retard ne peut pas être simplement annulé");
        }
        this.statutContrat = StatutContrat.ANNULE;
    }

    /**
     * Retourne une version modifiée du contrat, sans changer son identifiant ni son statut.
     *
     * @throws ContratNonModifiableException si le contrat n'est pas EN_ATTENTE
     * @throws IllegalArgumentException si une référence ou une date est invalide
     */
    public Contrat modifierDetails(
            ClientId clientId, Immatriculation vehiculeId, LocalDate dateDebut, LocalDate dateFin) {
        if (this.statutContrat != StatutContrat.EN_ATTENTE) {
            throw new ContratNonModifiableException("Seul un contrat EN_ATTENTE peut être modifié");
        }
        if (clientId == null) {
            throw new IllegalArgumentException("L'identifiant client est obligatoire");
        }
        if (vehiculeId == null) {
            throw new IllegalArgumentException("L'identifiant véhicule est obligatoire");
        }
        validerPeriode(dateDebut, dateFin);
        return new Contrat(this.id, clientId, vehiculeId, dateDebut, dateFin, this.statutContrat);
    }

    // --- Getters ---

    public ContractId getId() {
        return id;
    }

    public ClientId getClientId() {
        return clientId;
    }

    public Immatriculation getVehiculeId() {
        return vehiculeId;
    }

    public LocalDate getDateDebut() {
        return dateDebut;
    }

    public LocalDate getDateFin() {
        return dateFin;
    }

    public StatutContrat getStatutContrat() {
        return statutContrat;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Contrat contrat = (Contrat) obj;
        return Objects.equals(id, contrat.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}