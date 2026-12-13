package com.architecture.adapter.mongo.entities;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "vehicules")
public class VehiculeEntity {
    @Id
    private String immatriculation;
    private String marque;
    private String modele;
    private String motorisation;
    private String couleur;
    private String dateAcquisition;
    private String statut;

    public VehiculeEntity() {
    }

    public VehiculeEntity(
            String immatriculation, String marque, String modele, String motorisation,
            String couleur, String dateAcquisition, String statut) {
        this.immatriculation = immatriculation;
        this.marque = marque;
        this.modele = modele;
        this.motorisation = motorisation;
        this.couleur = couleur;
        this.dateAcquisition = dateAcquisition;
        this.statut = statut;
    }

    public String getImmatriculation() {
        return immatriculation;
    }

    public void setImmatriculation(String immatriculation) {
        this.immatriculation = immatriculation;
    }

    public String getMarque() {
        return marque;
    }

    public void setMarque(String marque) {
        this.marque = marque;
    }

    public String getModele() {
        return modele;
    }

    public void setModele(String modele) {
        this.modele = modele;
    }

    public String getMotorisation() {
        return motorisation;
    }

    public void setMotorisation(String motorisation) {
        this.motorisation = motorisation;
    }

    public String getCouleur() {
        return couleur;
    }

    public void setCouleur(String couleur) {
        this.couleur = couleur;
    }

    public String getDateAcquisition() {
        return dateAcquisition;
    }

    public void setDateAcquisition(String dateAcquisition) {
        this.dateAcquisition = dateAcquisition;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }
}
