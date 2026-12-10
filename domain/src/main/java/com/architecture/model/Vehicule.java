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

    public Vehicule(String immatriculation, String marque, String modele, String motorisation, String couleur, LocalDate dateAquisition, StatutVehicule statut) {
        this.immatriculation = requireNonBlank(immatriculation, "L'immatriculation est obligatoire").toUpperCase();
        setMarque(marque);
        setModele(modele);
        setMotorisation(motorisation);
        setCouleur(couleur);
        setDateAquisition(dateAquisition);
        this.statut = (statut != null) ? statut : StatutVehicule.DISPONIBLE;
    }

    // --- Règles et transitions d'état métier ---

    public boolean peutEtreLoue() {
        return this.statut != StatutVehicule.EN_PANNE;
    }

    public void demarrerLocation() {
        if (this.statut == StatutVehicule.EN_PANNE) {
            throw new IllegalStateException("Impossible de louer un véhicule en panne");
        }
        if (this.statut == StatutVehicule.EN_LOCATION) {
            throw new IllegalStateException("Le véhicule est déjà en location");
        }
        this.statut = StatutVehicule.EN_LOCATION;
    }

    public void terminerLocation() {
        if (this.statut != StatutVehicule.EN_LOCATION) {
            throw new IllegalStateException("Le véhicule n'est pas actuellement en location");
        }
        this.statut = StatutVehicule.DISPONIBLE;
    }

    public void declarerEnPanne() {
        this.statut = StatutVehicule.EN_PANNE;
    }

    public void remettreDisponible() {
        if (this.statut == StatutVehicule.EN_LOCATION) {
            throw new IllegalStateException("Impossible de remettre disponible un véhicule en cours de location");
        }
        this.statut = StatutVehicule.DISPONIBLE;
    }

    // --- Getters & Setters d'attributs ---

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
        this.marque = requireNonBlank(marque, "La marque est obligatoire");
    }

    public void setModele(String modele) {
        this.modele = requireNonBlank(modele, "Le modèle est obligatoire");
    }

    public void setMotorisation(String motorisation) {
        this.motorisation = requireNonBlank(motorisation, "La motorisation est obligatoire");
    }

    public void setCouleur(String couleur) {
        this.couleur = requireNonBlank(couleur, "La couleur est obligatoire");
    }

    public void setDateAquisition(LocalDate dateAquisition) {
        if (dateAquisition == null) {
            throw new IllegalArgumentException("La date d'acquisition est obligatoire");
        }
        if (dateAquisition.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La date d'acquisition ne peut pas être dans le futur");
        }
        this.dateAquisition = dateAquisition;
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