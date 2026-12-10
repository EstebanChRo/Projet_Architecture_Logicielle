package com.architecture.model;

import java.time.LocalDate;
import java.util.Objects;

public class Vehicule {
    private final String immatriculation;
    private String marque;
    private String modele;
    private String motorisation;
    private String couleur;
    private LocalDate dateAquisition;
    private StatutVehicule statut;

    public Vehicule( String immatriculation, String marque, String modele, String motorisation, String couleur, LocalDate dateAquisition, StatutVehicule statut) {
        this.immatriculation = immatriculation;
        this.marque = marque;
        this.modele = modele;
        this.motorisation = motorisation;
        this.couleur = couleur;
        this.dateAquisition = dateAquisition;
        this.statut = statut;
    }

    public String getImmatriculation() {
        return immatriculation;
    }

    public String getMarque() {
        return marque;
    }

    public String getModele() {
        return modele;
    }

    public String getMotorisation() {
        return motorisation;
    }

    public String getCouleur() {
        return couleur;
    }

    public LocalDate getDateAquisition() {
        return dateAquisition;
    }


    public StatutVehicule getStatut() {
        return statut;
    }

    public void setMarque(String marque) {
        this.marque = marque;
    }

    public void setModele(String modele) {
        this.modele = modele;
    }

    public void setMotorisation(String motorisation) {
        this.motorisation = motorisation;
    }

    public void setCouleur(String couleur) {
        this.couleur = couleur;
    }

    public void setDateAquisition(LocalDate dateAquisition) {
        this.dateAquisition = dateAquisition;
    }

    public void setStatut(StatutVehicule statut) {
        this.statut = statut;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || this.getClass() != obj.getClass()) return false;

        Vehicule vehicule = (Vehicule) obj;

        if (this.immatriculation != null && vehicule.immatriculation != null) {
            return this.immatriculation.equals(vehicule.immatriculation);
        }
        return Objects.equals(this.marque, vehicule.marque)
                && Objects.equals(this.modele, vehicule.modele)
                && Objects.equals(this.motorisation, vehicule.motorisation)
                && Objects.equals(this.couleur, vehicule.couleur)
                && Objects.equals(this.dateAquisition, vehicule.dateAquisition)
                && Objects.equals(this.statut, vehicule.statut);
    }

    @Override
    public int hashCode() {
        if (immatriculation != null) {
            return Objects.hash(this.immatriculation);
        }
        return Objects.hash(this.marque, this.modele, this.motorisation, this.couleur, this.dateAquisition, this.statut);
    }
}
