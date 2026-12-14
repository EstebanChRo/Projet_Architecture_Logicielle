package com.architecture.port.in;

import com.architecture.exception.VehiculeDejaExistantException;
import com.architecture.exception.RessourceIntrouvableException;
import com.architecture.model.Vehicule;
import com.architecture.model.Immatriculation;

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
     * @throws com.architecture.exception.VehiculeEnLocationException si le véhicule est créé EN_LOCATION
     */
    Vehicule create(Vehicule vehicule);

    /**
     * @throws RessourceIntrouvableException si aucun véhicule ne correspond à l'immatriculation
     */
    Vehicule read(Immatriculation immatriculation);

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
    void delete(Immatriculation immatriculation);

    /**
     * Déclare un véhicule en panne : il passe EN_PANNE et ne peut plus être loué,
     * puis un événement VehiculeEnPanneEvent est publié (port out VehiculeStatutEventPublisher).
     * L'annulation des contrats associés EN_ATTENTE est la réaction à cet événement
     * ({@link ContractUseCase#cancelPendingContractsOfDamagedVehicle}). Un contrat EN_COURS
     * reste inchangé ; l'événement signale si une location est impactée. La déclaration est
     * idempotente si le véhicule est déjà EN_PANNE (aucun événement n'est republié).
     *
     * @throws com.architecture.exception.RessourceIntrouvableException si aucun véhicule ne correspond à l'immatriculation
     */
    Vehicule declareDamaged(Immatriculation immatriculation);

    /**
     * Remet en état un véhicule : il redevient disponible à la location.
     *
     * @throws com.architecture.exception.RessourceIntrouvableException si aucun véhicule ne correspond à l'immatriculation
     * @throws com.architecture.exception.VehiculeEnLocationException   si le véhicule est actuellement en location
     */
    Vehicule declareRepaired(Immatriculation immatriculation);
}
