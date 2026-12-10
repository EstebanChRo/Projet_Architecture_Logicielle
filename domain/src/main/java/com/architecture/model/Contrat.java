package com.architecture.model;

import java.util.Objects;
import java.time.LocalDate;

public class Contrat {
    private final String id;
    private String clientId;
    private String vehiculeId;
    private LocalDate dateDebut;
    private LocalDate dateFin;
    private StatutContrat statutContrat;

    public Contrat(String id, String clientId, String vehiculeId, LocalDate dateDebut, LocalDate dateFin, StatutContrat statutContrat) {
        this.id = id;
        this.clientId = clientId;
        this.vehiculeId = vehiculeId;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.statutContrat = statutContrat;
    }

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

    public void setStatutContrat(StatutContrat statutContrat) {
        this.statutContrat = statutContrat;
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
