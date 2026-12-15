package com.architecture.adapter.writer;

import com.architecture.event.VehiculeEnPanneEvent;
import com.architecture.port.out.VehiculeStatutEventPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Adapter out : implémente le port {@link VehiculeStatutEventPublisher} en publiant les événements
 * sur le bus d'événements Spring en mémoire ({@link ApplicationEventPublisher}), sans broker externe.
 * <p>
 * L'événement du domaine est publié tel quel : c'est un record Java pur que Spring enveloppe dans un
 * {@code PayloadApplicationEvent}. Aucune sérialisation n'est nécessaire.
 * <p>
 * La diffusion est synchrone : les listeners s'exécutent dans le fil de l'appelant, avant le retour
 * de {@link #publish(VehiculeEnPanneEvent)}. Une exception levée par un listener est journalisée avec
 * le contexte de l'événement puis relancée telle quelle, pour que l'appelant conserve le type de
 * l'exception métier.
 * <p>
 * Pattern Adapter (GoF) : la cible est le port {@link VehiculeStatutEventPublisher}, l'adapté est
 * {@link ApplicationEventPublisher}. Le bus Spring sert aussi de canal au pattern Observer : il remet
 * l'événement aux observateurs abonnés (le listener de l'adapter-listener), que le domaine ne connaît pas.
 */
@Component
public class VehiculeStatutSpringEventPublisher implements VehiculeStatutEventPublisher {
    private static final Logger LOGGER = LoggerFactory.getLogger(VehiculeStatutSpringEventPublisher.class);

    private final ApplicationEventPublisher applicationEventPublisher;

    public VehiculeStatutSpringEventPublisher(ApplicationEventPublisher applicationEventPublisher) {
        this.applicationEventPublisher = Objects.requireNonNull(
                applicationEventPublisher, "Le publisher d'événements Spring est obligatoire");
    }

    @Override
    public void publish(VehiculeEnPanneEvent event) {
        Objects.requireNonNull(event, "L'événement à publier est obligatoire");
        LOGGER.info("Publication de VehiculeEnPanneEvent pour le véhicule {} (statut précédent : {}, déclaré le {})",
                event.immatriculation(), event.statutPrecedent(), event.dateDeclaration());
        try {
            applicationEventPublisher.publishEvent(event);
        } catch (RuntimeException e) {
            LOGGER.error("Un listener a échoué lors du traitement de VehiculeEnPanneEvent pour le véhicule {} : {}",
                    event.immatriculation(), e.toString());
            throw e;
        }
        LOGGER.debug("VehiculeEnPanneEvent pour le véhicule {} traité par les listeners", event.immatriculation());
    }
}
