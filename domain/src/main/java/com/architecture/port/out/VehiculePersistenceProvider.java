package com.architecture.port.out;

import com.architecture.model.Immatriculation;
import com.architecture.model.Vehicule;

import java.util.List;
import java.util.Optional;

/**
 * Port out de persistance pour les véhicules, identifiés par leur immatriculation.
 */
public interface VehiculePersistenceProvider {

    /** Enregistre un nouveau véhicule ou persiste ses modifications. */
    Vehicule save(Vehicule vehicule);

    Optional<Vehicule> findByImmatriculation(Immatriculation immatriculation);

    List<Vehicule> findAll();

    void deleteByImmatriculation(Immatriculation immatriculation);
}
