package com.architecture.port.in;

import com.architecture.exception.ChevauchementLocationException;
import com.architecture.exception.ContratNonModifiableException;
import com.architecture.exception.RessourceIntrouvableException;
import com.architecture.exception.VehiculeDejaEnLocationException;
import com.architecture.exception.VehiculeEnPanneException;
import com.architecture.model.Contrat;
import com.architecture.model.ContractId;
import com.architecture.model.Immatriculation;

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
     * @throws IllegalArgumentException       si la date de début est antérieure à aujourd'hui
     */
    Contrat create(Contrat contrat);

    /**
     * @throws RessourceIntrouvableException si aucun contrat ne correspond à l'identifiant
     */
    Contrat read(ContractId id);

    List<Contrat> readAll();

    /**
     * Met à jour un contrat existant (identifié par son id).
     *
     * @throws RessourceIntrouvableException  si le contrat n'existe pas
     * @throws ContratNonModifiableException  si l'état du contrat interdit la modification
     * @throws ChevauchementLocationException si la nouvelle période chevauche une autre location
     * @throws IllegalArgumentException       si la date de début est antérieure à aujourd'hui
     */
    Contrat update(Contrat contrat);

    /**
     * Supprime un contrat. Un contrat EN_COURS ne peut pas être supprimé : on perdrait
     * le lien entre le client et le véhicule qu'il n'a pas encore restitué.
     *
     * @throws RessourceIntrouvableException si aucun contrat ne correspond à l'identifiant
     * @throws ContratNonModifiableException si le contrat est EN_COURS
     */
    void delete(ContractId id);

    /**
     * Démarre la location : le contrat passe EN_COURS et le véhicule EN_LOCATION.
     *
     * @throws RessourceIntrouvableException    si le contrat ou son véhicule n'existe pas
     * @throws ContratNonModifiableException    si le contrat n'est pas EN_ATTENTE ou hors de sa période
     * @throws VehiculeEnPanneException         si le véhicule est en panne
     * @throws VehiculeDejaEnLocationException  si le véhicule est déjà en location
     */
    Contrat start(ContractId id);

    /**
     * Clôture la location au retour du véhicule : le contrat passe TERMINE
     * et le véhicule redevient DISPONIBLE.
     *
     * @throws RessourceIntrouvableException si le contrat ou son véhicule n'existe pas
     * @throws ContratNonModifiableException si le contrat n'est ni EN_COURS ni EN_RETARD
     */
    Contrat finish(ContractId id);

    /**
     * Annule un contrat : il passe ANNULE et ne bloque plus le véhicule.
     *
     * @throws RessourceIntrouvableException si aucun contrat ne correspond à l'identifiant
     * @throws ContratNonModifiableException si le contrat est EN_COURS, EN_RETARD ou TERMINE
     */
    Contrat cancel(ContractId id);

    /**
     * Passe EN_RETARD les contrats EN_COURS dont la date de fin est dépassée
     * sans restitution du véhicule (date du jour fournie par l'horloge du domaine).
     * L'opération doit être idempotente : la relancer ne modifie pas des contrats déjà traités.
     *
     * @return les contrats passés EN_RETARD lors de cet appel
     */
    List<Contrat> markLateContracts();

    /**
     * Annule les contrats EN_ATTENTE dont le véhicule n'a pas été restitué
     * par la location précédente (contrat en retard) et ne peut donc pas démarrer.
     * Le délai toléré est de zéro jour après la dateFin prévue ; le contrat suivant
     * n'est annulé qu'à partir de sa dateDebut.
     * L'opération doit être idempotente : la relancer ne modifie pas des contrats déjà traités.
     *
     * @return les contrats annulés lors de cet appel
     */
    List<Contrat> cancelContractsWithUnreturnedVehicle();

    /**
     * Annule les réservations jamais démarrées dont la période est entièrement passée :
     * contrats EN_ATTENTE dont la dateFin est antérieure à aujourd'hui (client absent, « no-show »).
     * <p>
     * Un tel contrat ne peut plus démarrer ({@link #start} refuse un démarrage après la dateFin) ;
     * sans ce traitement, il resterait EN_ATTENTE indéfiniment et, comme il compte parmi les
     * contrats actifs, il empêcherait de supprimer le client et le véhicule.
     * L'opération est idempotente : la relancer ne modifie pas des contrats déjà annulés.
     *
     * @return les contrats annulés lors de cet appel
     */
    List<Contrat> cancelExpiredPendingContracts();

    /**
     * Annule les contrats EN_ATTENTE d'un véhicule déclaré en panne : ils ne pourront pas démarrer.
     * Les contrats EN_COURS ou EN_RETARD restent inchangés (le client a toujours le véhicule).
     * Si le véhicule n'est plus EN_PANNE (réparé entre-temps), aucun contrat n'est annulé.
     * L'opération est idempotente : la relancer ne modifie pas des contrats déjà annulés.
     *
     * @param immatriculation véhicule déclaré en panne
     * @return les contrats annulés lors de cet appel
     * @throws RessourceIntrouvableException si aucun véhicule ne correspond à l'immatriculation
     */
    List<Contrat> cancelPendingContractsOfDamagedVehicle(Immatriculation immatriculation);

    /**
     * Filet de sécurité : annule les contrats EN_ATTENTE de tous les véhicules actuellement EN_PANNE.
     * <p>
     * En fonctionnement normal, ces contrats sont annulés à la déclaration de panne, par la réaction à
     * l'événement ({@link #cancelPendingContractsOfDamagedVehicle}). Ce traitement rattrape les cas où
     * cette réaction a échoué : le véhicule est déjà enregistré EN_PANNE et {@code declareDamaged}
     * ne republie pas l'événement. Un contrat dont le véhicule n'existe plus est ignoré.
     * L'opération est idempotente : la relancer ne modifie pas des contrats déjà annulés.
     *
     * @return les contrats annulés lors de cet appel (vide si la réaction à l'événement a fonctionné)
     */
    List<Contrat> cancelPendingContractsOfDamagedVehicles();
}
