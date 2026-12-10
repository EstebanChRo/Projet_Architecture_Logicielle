package com.architecture.model;

import java.time.LocalDate;
import java.util.Objects;

public class Client {
    private final String id;
    private String prenom;
    private String nom;
    private LocalDate dateNaissance;
    private String numPermis;
    private String adresse;

    public Client(String id, String prenom, String nom, LocalDate dateNaissance, String numPermis, String adresse) {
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
        this.prenom = requireNonBlank(prenom, "Le prénom est obligatoire");
    }

    public void setNom(String nom) {
        this.nom = requireNonBlank(nom, "Le nom est obligatoire");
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
        this.numPermis = requireNonBlank(numPermis, "Le numéro de permis est obligatoire").toUpperCase();
    }

    public void setAdresse(String adresse) {
        this.adresse = requireNonBlank(adresse, "L'adresse est obligatoire");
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

        Client client = (Client) obj;

        if (this.id != null && client.id != null) {
            return this.id.equals(client.id);
        }
        return Objects.equals(this.nom, client.nom)
                && Objects.equals(this.prenom, client.prenom)
                && Objects.equals(this.dateNaissance, client.dateNaissance)
                && Objects.equals(this.numPermis, client.numPermis)
                && Objects.equals(this.adresse, client.adresse);
    }

    @Override
    public int hashCode() {
        if (id != null) {
            return Objects.hash(this.id);
        }
        return Objects.hash(this.nom, this.prenom, this.dateNaissance, this.numPermis, this.adresse);
    }
}