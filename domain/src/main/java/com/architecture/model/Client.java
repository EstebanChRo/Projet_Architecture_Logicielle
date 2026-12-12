package com.architecture.model;

import java.time.LocalDate;
import java.util.Objects;

public class Client {
    private final ClientId id;
    private String prenom;
    private String nom;
    private LocalDate dateNaissance;
    private NumPermis numPermis;
    private String adresse;

    public Client(ClientId id, String prenom, String nom, LocalDate dateNaissance, NumPermis numPermis, String adresse) {
        if (id == null) {
            throw new IllegalArgumentException("L'identifiant client est obligatoire");
        }
        this.id = id;
        setPrenom(prenom);
        setNom(nom);
        setDateNaissance(dateNaissance);
        setNumPermis(numPermis);
        setAdresse(adresse);
    }

    public boolean aMemeIdentite(Client autre) {
        if (autre == null) return false;
        return this.nom.equalsIgnoreCase(autre.nom)
                && this.prenom.equalsIgnoreCase(autre.prenom)
                && this.dateNaissance.equals(autre.dateNaissance);
    }

    public ClientId getId() {
        return id;
    }

    public String getPrenom() {
        return prenom;
    }

    public String getNom() {
        return nom;
    }

    public LocalDate getDateNaissance() {
        return dateNaissance;
    }

    public NumPermis getNumPermis() {
        return numPermis;
    }

    public String getAdresse() {
        return adresse;
    }

    public void setPrenom(String prenom) {
        this.prenom = ValidationTexte.obligatoire(prenom, "Le prénom est obligatoire");
    }

    public void setNom(String nom) {
        this.nom = ValidationTexte.obligatoire(nom, "Le nom est obligatoire");
    }

    public void setDateNaissance(LocalDate dateNaissance) {
        if (dateNaissance == null) {
            throw new IllegalArgumentException("La date de naissance est obligatoire");
        }
        if (dateNaissance.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La date de naissance ne peut pas être dans le futur");
        }
        this.dateNaissance = dateNaissance;
    }

    public void setNumPermis(NumPermis numPermis) {
        if (numPermis == null) {
            throw new IllegalArgumentException("Le numéro de permis est obligatoire");
        }
        this.numPermis = numPermis;
    }

    public void setAdresse(String adresse) {
        this.adresse = ValidationTexte.obligatoire(adresse, "L'adresse est obligatoire");
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Client client = (Client) obj;
        return Objects.equals(id, client.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}