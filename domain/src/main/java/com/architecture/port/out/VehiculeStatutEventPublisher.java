package com.architecture.port.out;

import com.architecture.event.VehiculeEnPanneEvent;

/**
 * Port out de publication des événements de changement de statut d'un véhicule.
 */
public interface VehiculeStatutEventPublisher {

    void publish(VehiculeEnPanneEvent event);
}
