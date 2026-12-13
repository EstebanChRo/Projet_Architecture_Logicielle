package com.architecture.adapter.mongo.entities;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "clients")
@CompoundIndexes({
        @CompoundIndex(
                name = "identite",
                def = "{'nom': 1, 'prenom': 1, 'dateNaissance': 1}",
                unique = true,
                collation = "{'locale': 'fr', 'strength': 2}")
})
public class ClientEntity {
    @Id
    private String id;
    private String prenom;
    private String nom;
    private String dateNaissance;
    @Indexed(name = "numPermis", unique = true)
    private String numPermis;
    private String adresse;

    public ClientEntity() {
    }

    public ClientEntity(
            String id, String prenom, String nom, String dateNaissance, String numPermis, String adresse) {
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

    public void setId(String id) {
        this.id = id;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getDateNaissance() {
        return dateNaissance;
    }

    public void setDateNaissance(String dateNaissance) {
        this.dateNaissance = dateNaissance;
    }

    public String getNumPermis() {
        return numPermis;
    }

    public void setNumPermis(String numPermis) {
        this.numPermis = numPermis;
    }

    public String getAdresse() {
        return adresse;
    }

    public void setAdresse(String adresse) {
        this.adresse = adresse;
    }
}
