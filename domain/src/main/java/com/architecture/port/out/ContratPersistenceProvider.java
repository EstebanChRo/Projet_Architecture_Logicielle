package com.architecture.port.out;

import com.architecture.model.ContractId;
import com.architecture.model.Contrat;
import com.architecture.model.Immatriculation;

import java.time.LocalDate;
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

    /**
     * Retourne tous les contrats du véhicule dont la période chevauche la période demandée.
     * Le domaine applique ensuite les règles liées au statut de chaque contrat.
     */
    List<Contrat> findOverlappingByVehiculeAndPeriod(
            Immatriculation immatriculation, LocalDate dateDebut, LocalDate dateFin);

    void deleteById(ContractId id);
}
