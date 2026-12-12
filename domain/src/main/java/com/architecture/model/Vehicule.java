package com.architecture.model;

import com.architecture.exception.VehiculeDejaEnLocationException;
import com.architecture.exception.VehiculeEnLocationException;
import com.architecture.exception.VehiculeEnPanneException;
import com.architecture.exception.VehiculePasEnLocationException;

import java.time.LocalDate;
import java.util.Objects;

public class Vehicule {
    private final Immatriculation immatriculation;
    private String marque;
    private String modele;
    private String motorisation;
    private String couleur;
    private LocalDate dateAcquisition;
    private StatutVehicule statut;

    public Vehicule(Immatriculation immatriculation, String marque, String modele, String motorisation, String couleur, LocalDate dateAcquisition, StatutVehicule statut) {
        if (immatriculation == null) {
            throw new IllegalArgumentException("L'immatriculation est obligatoire");
        }
        this.immatriculation = immatriculation;
        setMarque(marque);
        setModele(modele);
        setMotorisation(motorisation);
        setCouleur(couleur);
        setdateAcquisition(dateAcquisition);
        this.statut = (statut != null) ? statut : StatutVehicule.DISPONIBLE;
    }

    // --- Règles et transitions d'état métier ---

    public boolean peutEtreLoue() {
        return this.statut != StatutVehicule.EN_PANNE;
    }

    public void demarrerLocation() {
        if (this.statut == StatutVehicule.EN_PANNE) {
            throw new VehiculeEnPanneException("Impossible de louer un véhicule en panne");
        }
        if (this.statut == StatutVehicule.EN_LOCATION) {
            throw new VehiculeDejaEnLocationException("Le véhicule est déjà en location");
        }
        this.statut = StatutVehicule.EN_LOCATION;
    }

    public void terminerLocation() {
        if (this.statut != StatutVehicule.EN_LOCATION) {
            throw new VehiculePasEnLocationException("Le véhicule n'est pas actuellement en location");
        }
        this.statut = StatutVehicule.DISPONIBLE;
    }

    public void declarerEnPanne() {
        this.statut = StatutVehicule.EN_PANNE;
    }

    public void remettreDisponible() {
        if (this.statut == StatutVehicule.EN_LOCATION) {
            throw new VehiculeEnLocationException(
                    "Impossible de remettre disponible un véhicule en cours de location");
        }
        this.statut = StatutVehicule.DISPONIBLE;
    }

    /**
     * Modifie les caractéristiques sans altérer l'immatriculation ni le statut métier.
     */
    public void modifierCaracteristiques(
            String marque, String modele, String motorisation, String couleur, LocalDate dateAcquisition) {
        setMarque(marque);
        setModele(modele);
        setMotorisation(motorisation);
        setCouleur(couleur);
        setdateAcquisition(dateAcquisition);
    }

    // --- Getters & Setters d'attributs ---

    public Immatriculation getImmatriculation() {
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

    public LocalDate getdateAcquisition() {
        return dateAcquisition;
    }

    public StatutVehicule getStatut() {
        return statut;
    }

    public void setMarque(String marque) {
        this.marque = ValidationTexte.obligatoire(marque, "La marque est obligatoire");
    }

    public void setModele(String modele) {
        this.modele = ValidationTexte.obligatoire(modele, "Le modèle est obligatoire");
    }

    public void setMotorisation(String motorisation) {
        this.motorisation = ValidationTexte.obligatoire(motorisation, "La motorisation est obligatoire");
    }

    public void setCouleur(String couleur) {
        this.couleur = ValidationTexte.obligatoire(couleur, "La couleur est obligatoire");
    }

    public void setdateAcquisition(LocalDate dateAcquisition) {
        if (dateAcquisition == null) {
            throw new IllegalArgumentException("La date d'acquisition est obligatoire");
        }
        if (dateAcquisition.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La date d'acquisition ne peut pas être dans le futur");
        }
        this.dateAcquisition = dateAcquisition;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Vehicule vehicule = (Vehicule) obj;
        return Objects.equals(immatriculation, vehicule.immatriculation);
    }

    @Override
    public int hashCode() {
        return Objects.hash(immatriculation);
    }
}