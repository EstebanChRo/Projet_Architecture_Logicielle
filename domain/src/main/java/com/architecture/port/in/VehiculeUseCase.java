package com.architecture.port.in;

import com.architecture.exception.VehiculeDejaExistantException;
import com.architecture.exception.RessourceIntrouvableException;
import com.architecture.model.Vehicule;

import java.util.List;

/**
 * Port in : cas d'utilisation métier exposés pour la gestion des véhicules.
 * Un véhicule est identifié par son immatriculation.
 */
public interface VehiculeUseCase {

    /**
     * Ajoute un véhicule au parc.
     *
     * @throws VehiculeDejaExistantException si l'immatriculation est déjà utilisée
     */
    Vehicule create(Vehicule vehicule);

    /**
     * @throws RessourceIntrouvableException si aucun véhicule ne correspond à l'immatriculation
     */
    Vehicule read(String immatriculation);

    List<Vehicule> readAll();

    /**
     * Met à jour un véhicule existant (identifié par son immatriculation).
     *
     * @throws RessourceIntrouvableException si le véhicule n'existe pas
     */
    Vehicule update(Vehicule vehicule);

    /**
     * @throws RessourceIntrouvableException si aucun véhicule ne correspond à l'immatriculation
     */
    void delete(String immatriculation);
}
