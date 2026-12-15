package com.architecture.application.transaction;

import com.architecture.model.ContractId;
import com.architecture.model.Contrat;
import com.architecture.model.Immatriculation;
import com.architecture.port.in.ContractUseCase;

import java.util.List;
import java.util.Objects;

/**
 * Décorateur du cas d'utilisation des contrats : chaque opération d'écriture s'exécute dans une
 * transaction, rejouée en cas de conflit.
 * <p>
 * Le domaine ne connaît ni Spring ni MongoDB : la frontière transactionnelle est posée ici, dans
 * l'application, autour du port in. On obtient ainsi :
 * <ul>
 *     <li>pas de double réservation : vérification des chevauchements et enregistrement forment un
 *     tout, sérialisé par véhicule grâce à {@code VehiculePersistenceProvider.verrouillerPourReservation} ;</li>
 *     <li>démarrage et clôture atomiques : le contrat et le véhicule sont enregistrés ensemble, ou pas
 *     du tout.</li>
 * </ul>
 * Les lectures sont déléguées sans transaction.
 * <p>
 * Pattern Decorator (GoF) : le décorateur implémente la même interface ({@link ContractUseCase}) que
 * l'objet qu'il enveloppe, reçu par constructeur. {@code ContractService} n'est pas modifié, et c'est
 * {@code DomainConfiguration} qui choisit de l'envelopper.
 */
public class TransactionalContractUseCaseDecorator implements ContractUseCase {
    private final ContractUseCase delegue;
    private final ExecuteurTransactionnel executeur;

    public TransactionalContractUseCaseDecorator(ContractUseCase delegue, ExecuteurTransactionnel executeur) {
        this.delegue = Objects.requireNonNull(delegue, "Le cas d'utilisation décoré est obligatoire");
        this.executeur = Objects.requireNonNull(executeur, "L'exécuteur transactionnel est obligatoire");
    }

    @Override
    public Contrat create(Contrat contrat) {
        return executeur.executer(() -> delegue.create(contrat));
    }

    @Override
    public Contrat read(ContractId id) {
        return delegue.read(id);
    }

    @Override
    public List<Contrat> readAll() {
        return delegue.readAll();
    }

    @Override
    public Contrat update(Contrat contrat) {
        return executeur.executer(() -> delegue.update(contrat));
    }

    @Override
    public void delete(ContractId id) {
        executeur.executer(() -> delegue.delete(id));
    }

    @Override
    public Contrat start(ContractId id) {
        return executeur.executer(() -> delegue.start(id));
    }

    @Override
    public Contrat finish(ContractId id) {
        return executeur.executer(() -> delegue.finish(id));
    }

    @Override
    public Contrat cancel(ContractId id) {
        return executeur.executer(() -> delegue.cancel(id));
    }

    @Override
    public List<Contrat> markLateContracts() {
        return executeur.executer(delegue::markLateContracts);
    }

    @Override
    public List<Contrat> cancelContractsWithUnreturnedVehicle() {
        return executeur.executer(delegue::cancelContractsWithUnreturnedVehicle);
    }

    @Override
    public List<Contrat> cancelPendingContractsOfDamagedVehicle(Immatriculation immatriculation) {
        return executeur.executer(() -> delegue.cancelPendingContractsOfDamagedVehicle(immatriculation));
    }

    @Override
    public List<Contrat> cancelPendingContractsOfDamagedVehicles() {
        return executeur.executer(delegue::cancelPendingContractsOfDamagedVehicles);
    }

    @Override
    public List<Contrat> cancelExpiredPendingContracts() {
        return executeur.executer(delegue::cancelExpiredPendingContracts);
    }
}
