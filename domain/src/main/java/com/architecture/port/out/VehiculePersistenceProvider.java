package com.architecture.port.out;

import com.architecture.model.Immatriculation;
import com.architecture.model.Vehicule;

import java.util.List;
import java.util.Optional;

/**
 * Port out de persistance pour les véhicules, identifiés par leur immatriculation.
 */
public interface VehiculePersistenceProvider {

    /** Crée un véhicule et échoue s'il existe déjà. */
    Vehicule create(Vehicule vehicule);

    /** Persiste les modifications d'un véhicule existant. */
    Vehicule save(Vehicule vehicule);

    /**
     * Réserve le véhicule pour l'opération en cours, avant de vérifier ses disponibilités : de deux
     * opérations concurrentes qui réservent le même véhicule, une seule peut aboutir, l'autre est
     * rejouée ou échoue. Sans cela, deux réservations simultanées pourraient chacune constater
     * l'absence de chevauchement puis s'enregistrer toutes les deux.
     *
     * @throws com.architecture.exception.RessourceIntrouvableException si le véhicule n'existe pas
     */
    void verrouillerPourReservation(Immatriculation immatriculation);

    Optional<Vehicule> findByImmatriculation(Immatriculation immatriculation);

    List<Vehicule> findAll();

    void deleteByImmatriculation(Immatriculation immatriculation);
}
