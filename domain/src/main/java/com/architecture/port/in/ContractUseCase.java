package com.architecture.port.in;

import com.architecture.exception.RessourceIntrouvableException;
import com.architecture.exception.VehiculeEnPanneException;
import com.architecture.exception.ChevauchementLocationException;
import com.architecture.exception.ContratNonModifiableException;
import com.architecture.model.Contrat;
import com.architecture.model.ContractId;

import java.util.List;

/**
 * Port in : cas d'utilisation métier exposés pour la gestion des contrats de location.
 */
public interface ContractUseCase {

    /**
     * Crée (réserve) un contrat de location.
     *
     * @throws RessourceIntrouvableException  si le client ou le véhicule n'existe pas
     * @throws VehiculeEnPanneException       si le véhicule est en panne
     * @throws ChevauchementLocationException si le véhicule est déjà loué sur la période
     */
    Contrat create(Contrat contrat);

    /**
     * @throws com.architecture.exception.RessourceIntrouvableException si aucun contrat ne correspond à l'identifiant
     */
    Contrat read(ContractId id);

    List<Contrat> readAll();

    /**
     * Met à jour un contrat existant (identifié par son id).
     *
     * @throws RessourceIntrouvableException  si le contrat n'existe pas
     * @throws ContratNonModifiableException  si l'état du contrat interdit la modification
     * @throws ChevauchementLocationException si la nouvelle période chevauche une autre location
     */
    Contrat update(Contrat contrat);

    /**
     * @throws RessourceIntrouvableException si aucun contrat ne correspond à l'identifiant
     */
    void delete(ContractId id);

    /**
     * Annule les contrats EN_ATTENTE dont le véhicule n'a pas été restitué
     * par la location précédente (contrat en retard) et ne peut donc pas démarrer.
     * Le délai toléré avant annulation est une règle définie dans le domaine.
     * L'opération doit être idempotente : la relancer ne modifie pas des contrats déjà traités.
     *
     * @return les contrats annulés lors de cet appel
     */
    List<Contrat> cancelContractsWithUnreturnedVehicle();
}
