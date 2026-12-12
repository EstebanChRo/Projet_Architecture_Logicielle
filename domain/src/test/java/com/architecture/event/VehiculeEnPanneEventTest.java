package com.architecture.event;

import com.architecture.model.Immatriculation;
import com.architecture.model.StatutVehicule;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VehiculeEnPanneEventTest {
    private static final Immatriculation IMMATRICULATION = new Immatriculation("AB-123-CD");
    private static final Instant MAINTENANT = Instant.parse("2026-01-10T09:00:00Z");

    @Test
    void carriesVehicleAndTimestamp() {
        VehiculeEnPanneEvent event =
                new VehiculeEnPanneEvent(IMMATRICULATION, StatutVehicule.DISPONIBLE, MAINTENANT);

        assertEquals(IMMATRICULATION, event.immatriculation());
        assertEquals(StatutVehicule.DISPONIBLE, event.statutPrecedent());
        assertEquals(MAINTENANT, event.dateDeclaration());
    }

    @Test
    void flagsImpactOnRunningRentalOnlyWhenVehicleWasRented() {
        assertTrue(new VehiculeEnPanneEvent(IMMATRICULATION, StatutVehicule.EN_LOCATION, MAINTENANT)
                .impacteUneLocationEnCours());
        assertFalse(new VehiculeEnPanneEvent(IMMATRICULATION, StatutVehicule.DISPONIBLE, MAINTENANT)
                .impacteUneLocationEnCours());
    }

    @Test
    void rejectsMissingFields() {
        assertThrows(IllegalArgumentException.class,
                () -> new VehiculeEnPanneEvent(null, StatutVehicule.DISPONIBLE, MAINTENANT));
        assertThrows(IllegalArgumentException.class,
                () -> new VehiculeEnPanneEvent(IMMATRICULATION, null, MAINTENANT));
        assertThrows(IllegalArgumentException.class,
                () -> new VehiculeEnPanneEvent(IMMATRICULATION, StatutVehicule.DISPONIBLE, null));
    }

    @Test
    void doesNotDependOnSpring() {
        assertEquals(Record.class, VehiculeEnPanneEvent.class.getSuperclass());
    }
}
