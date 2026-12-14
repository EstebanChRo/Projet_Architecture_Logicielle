package com.architecture.adapter.scheduler;

import com.architecture.model.Contrat;
import com.architecture.port.in.ContractUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * Adapter in : exécute périodiquement les traitements de contrats exposés par
 * le port in {@link ContractUseCase}.
 * <p>
 * Les décisions métier restent déléguées au domaine ; le scheduler journalise
 * uniquement les contrats traités et les erreurs rencontrées.
 * <p>
 * Un cycle comporte trois étapes indépendantes : l'échec de l'une n'empêche pas les autres.
 * <ol>
 *     <li>Contrats et temps qui passe : retards puis annulations faute de restitution (dans cet ordre).</li>
 *     <li>Réservations expirées : annulation des contrats EN_ATTENTE jamais démarrés dont la
 *     période est entièrement passée (client absent).</li>
 *     <li>Filet de sécurité "véhicule en panne" : annulation des contrats EN_ATTENTE de véhicules
 *     EN_PANNE que la réaction à l'événement de panne n'a pas traités.</li>
 * </ol>
 */
@Component
public class ContratScheduler {
    private static final Logger LOGGER = LoggerFactory.getLogger(ContratScheduler.class);

    private final ContractUseCase contractUseCase;

    public ContratScheduler(ContractUseCase contractUseCase) {
        this.contractUseCase = Objects.requireNonNull(
                contractUseCase, "Le cas d'utilisation des contrats est obligatoire");
    }

    @Scheduled(fixedDelayString = "${scheduler.contrats.intervalle:PT5M}")
    public void traiterContrats() {
        traiterRetards();
        annulerReservationsExpirees();
        rattraperAnnulationsPourPanne();
    }

    private void traiterRetards() {
        try {
            List<Contrat> contratsPassesEnRetard = contractUseCase.markLateContracts();
            if (!contratsPassesEnRetard.isEmpty()) {
                LOGGER.info("{} contrat(s) passé(s) EN_RETARD", contratsPassesEnRetard.size());
            }

            List<Contrat> contratsAnnules = contractUseCase.cancelContractsWithUnreturnedVehicle();
            if (!contratsAnnules.isEmpty()) {
                List<?> ids = contratsAnnules.stream()
                        .map(contrat -> contrat.getId().valeur())
                        .toList();
                LOGGER.warn("{} contrat(s) annulé(s) faute de restitution du véhicule ; "
                                + "les clients concernés doivent être prévenus. Identifiants : {}",
                        contratsAnnules.size(), ids);
            }

            if (contratsPassesEnRetard.isEmpty() && contratsAnnules.isEmpty()) {
                LOGGER.debug("Aucun contrat passé EN_RETARD ni annulé faute de restitution lors de ce cycle");
            }
        } catch (RuntimeException e) {
            LOGGER.error("Échec du traitement planifié des contrats", e);
        }
    }

    private void annulerReservationsExpirees() {
        try {
            List<Contrat> contratsAnnules = contractUseCase.cancelExpiredPendingContracts();
            if (!contratsAnnules.isEmpty()) {
                List<?> ids = contratsAnnules.stream()
                        .map(contrat -> contrat.getId().valeur())
                        .toList();
                LOGGER.info("{} réservation(s) jamais démarrée(s) annulée(s) après leur date de fin. "
                                + "Identifiants : {}",
                        contratsAnnules.size(), ids);
            }
        } catch (RuntimeException e) {
            LOGGER.error("Échec de l'annulation des réservations expirées", e);
        }
    }

    private void rattraperAnnulationsPourPanne() {
        try {
            List<Contrat> contratsAnnules = contractUseCase.cancelPendingContractsOfDamagedVehicles();
            if (!contratsAnnules.isEmpty()) {
                List<?> ids = contratsAnnules.stream()
                        .map(contrat -> contrat.getId().valeur())
                        .toList();
                LOGGER.warn("{} contrat(s) EN_ATTENTE de véhicules en panne annulé(s) par le filet de sécurité : "
                                + "la réaction à l'événement de panne n'a pas abouti. Identifiants : {}",
                        contratsAnnules.size(), ids);
            }
        } catch (RuntimeException e) {
            LOGGER.error("Échec du rattrapage des contrats de véhicules en panne", e);
        }
    }
}
