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
        this.prenom = prenom;
        this.nom = nom;
        this.dateNaissance = dateNaissance;
        this.numPermis = numPermis;
        this.adresse = adresse;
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
        this.prenom = prenom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public void setDateNaissance(LocalDate dateNaissance) {
        this.dateNaissance = dateNaissance;
    }

    public void setNumPermis(String numPermis) {
        this.numPermis = numPermis;
    }

    public void setAdresse(String adresse) {
        this.adresse = adresse;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || this.getClass() != obj.getClass()) return false;

        Client client = (Client) obj;

        if (this.id != null && client.id != null) {
            return this.id.equals(client.id);
        }
        return Objects.equals(nom, client.nom)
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