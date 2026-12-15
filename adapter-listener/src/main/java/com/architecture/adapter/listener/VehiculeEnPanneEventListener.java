package com.architecture.adapter.listener;

import com.architecture.event.VehiculeEnPanneEvent;
import com.architecture.model.Contrat;
import com.architecture.model.Immatriculation;
import com.architecture.port.in.ContractUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * Adapter in : réagit à la déclaration de panne d'un véhicule ({@link VehiculeEnPanneEvent})
 * reçue sur le bus d'événements Spring en mémoire.
 * <p>
 * Le listener ne porte aucune règle métier : il extrait l'immatriculation de l'événement et
 * délègue l'annulation des contrats EN_ATTENTE au port in {@link ContractUseCase}.
 * <p>
 * Exécution synchrone (pas de {@code @Async}) : la réaction a lieu dans le même fil que la
 * déclaration de panne, et la réponse de l'appel déclencheur reflète l'état final. Cela ordonne
 * les étapes dans ce fil seulement : un démarrage concurrent qui a lu le véhicule avant la panne
 * n'est pas bloqué (aucune transaction ni verrou entre requêtes). Une erreur est journalisée puis
 * remonte à l'émetteur.
 * <p>
 * Pattern Observer : ce listener est l'observateur de {@link VehiculeEnPanneEvent}. Il s'abonne par
 * {@code @EventListener}, sans que le service véhicule, qui publie l'événement, sache qu'il existe.
 */
@Component
public class VehiculeEnPanneEventListener {
    private static final Logger LOGGER = LoggerFactory.getLogger(VehiculeEnPanneEventListener.class);

    private final ContractUseCase contractUseCase;

    public VehiculeEnPanneEventListener(ContractUseCase contractUseCase) {
        this.contractUseCase = Objects.requireNonNull(contractUseCase, "Le cas d'utilisation des contrats est obligatoire");
    }

    @EventListener
    public void onVehiculeEnPanne(VehiculeEnPanneEvent event) {
        Immatriculation immatriculation = event.immatriculation();
        LOGGER.info("Panne déclarée pour le véhicule {} le {} (statut précédent : {})",
                immatriculation, event.dateDeclaration(), event.statutPrecedent());

        if (event.impacteUneLocationEnCours()) {
            LOGGER.warn("Le véhicule {} est tombé en panne pendant une location en cours : "
                    + "le contrat EN_COURS est conservé, une prise en charge du client est nécessaire",
                    immatriculation);
        }

        List<Contrat> contratsAnnules;
        try {
            contratsAnnules = contractUseCase.cancelPendingContractsOfDamagedVehicle(immatriculation);
        } catch (RuntimeException e) {
            LOGGER.error("Échec de l'annulation des contrats en attente du véhicule en panne {}",
                    immatriculation, e);
            throw e;
        }

        LOGGER.info("{} contrat(s) EN_ATTENTE annulé(s) suite à la panne du véhicule {}",
                contratsAnnules.size(), immatriculation);
    }
}
