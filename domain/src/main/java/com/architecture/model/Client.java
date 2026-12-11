package com.architecture.model;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;

public class Client {
    private final String id;
    private String prenom;
    private String nom;
    private LocalDate dateNaissance;
    private String numPermis;
    private String adresse;

    public Client(String id, String prenom, String nom, LocalDate dateNaissance, String numPermis, String adresse) {
        this.id = ValidationTexte.obligatoire(id, "L'identifiant client est obligatoire");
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

    public String getId() {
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

    public String getNumPermis() {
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

    public void setNumPermis(String numPermis) {
        this.numPermis = ValidationTexte.obligatoire(numPermis, "Le numéro de permis est obligatoire")
                .toUpperCase(Locale.ROOT);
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