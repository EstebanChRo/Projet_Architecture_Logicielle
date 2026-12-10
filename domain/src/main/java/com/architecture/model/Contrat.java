package com.architecture.model;

import java.time.LocalDate;
import java.util.Objects;

public class Contrat {
    private final String id;
    private final String clientId;
    private final String vehiculeId;
    private LocalDate dateDebut;
    private LocalDate dateFin;
    private StatutContrat statutContrat;

    public Contrat(String id, String clientId, String vehiculeId, LocalDate dateDebut, LocalDate dateFin, StatutContrat statutContrat) {
        this.id = id;
        this.clientId = requireNonBlank(clientId, "L'identifiant client est obligatoire");
        this.vehiculeId = requireNonBlank(vehiculeId, "L'identifiant véhicule est obligatoire");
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
            throw new IllegalStateException("Seul un contrat EN_ATTENTE peut être démarré");
        }
        this.statutContrat = StatutContrat.EN_COURS;
    }

    public void terminer() {
        if (this.statutContrat != StatutContrat.EN_COURS && this.statutContrat != StatutContrat.EN_RETARD) {
            throw new IllegalStateException("Seul un contrat EN_COURS ou EN_RETARD peut être terminé");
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
            throw new IllegalStateException("Un contrat déjà TERMINE ne peut pas être annulé");
        }
        if (this.statutContrat == StatutContrat.EN_COURS || this.statutContrat == StatutContrat.EN_RETARD) {
            throw new IllegalStateException("Un contrat en cours ou en retard ne peut pas être simplement annulé");
        }
        this.statutContrat = StatutContrat.ANNULE;
    }

    // --- Getters ---

    public String getId() {
        return id;
    }

    public String getClientId() {
        return clientId;
    }

    public String getVehiculeId() {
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

    private static String requireNonBlank(String valeur, String message) {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return valeur.trim();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || this.getClass() != obj.getClass()) return false;

        Contrat contrat = (Contrat) obj;

        if (this.id != null && contrat.id != null) {
            return this.id.equals(contrat.id);
        }
        return Objects.equals(this.clientId, contrat.clientId)
                && Objects.equals(this.vehiculeId, contrat.vehiculeId)
                && Objects.equals(this.dateDebut, contrat.dateDebut)
                && Objects.equals(this.dateFin, contrat.dateFin)
                && Objects.equals(this.statutContrat, contrat.statutContrat);
    }

    @Override
    public int hashCode() {
        if (id != null) {
            return Objects.hash(this.id);
        }
        return Objects.hash(this.clientId, this.vehiculeId, this.dateDebut, this.dateFin, this.statutContrat);
    }
}