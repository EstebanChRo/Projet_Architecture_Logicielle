package com.architecture.port.out;

import com.architecture.model.ContractId;
import com.architecture.model.Contrat;
import com.architecture.model.Immatriculation;
import com.architecture.model.StatutContrat;

import java.util.List;
import java.util.Optional;

/**
 * Port out de persistance pour les contrats.
 */
public interface ContratPersistenceProvider {

    /** Enregistre un nouveau contrat ou persiste ses modifications. */
    Contrat save(Contrat contrat);

    Optional<Contrat> findById(ContractId id);

    List<Contrat> findAll();

    List<Contrat> findByVehiculeId(Immatriculation immatriculation);

    List<Contrat> findByStatut(StatutContrat statut);

    void deleteById(ContractId id);
}
