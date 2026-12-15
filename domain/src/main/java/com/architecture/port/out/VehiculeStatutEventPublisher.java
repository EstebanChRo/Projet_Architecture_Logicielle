package com.architecture.port.out;

import com.architecture.event.VehiculeEnPanneEvent;

/**
 * Port out de publication des événements de changement de statut d'un véhicule.
 * <p>
 * Pattern Observer : le domaine publie un événement sans connaître ses observateurs. L'annulation des
 * contrats est un observateur parmi d'autres possibles, abonné côté adapters : le service véhicule ne
 * dépend donc pas des contrats.
 */
public interface VehiculeStatutEventPublisher {

    void publish(VehiculeEnPanneEvent event);
}
