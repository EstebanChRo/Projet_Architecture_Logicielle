package com.architecture.model;

import com.architecture.exception.ContratNonModifiableException;
import com.architecture.exception.VehiculeDejaEnLocationException;
import com.architecture.exception.VehiculeEnLocationException;
import com.architecture.exception.VehiculeEnPanneException;
import com.architecture.exception.VehiculePasEnLocationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertThrows;

class ExceptionsMetierTest {
    @Test
    void contractTransitionsUseExplicitBusinessException() {
        Contrat contrat = contrat(StatutContrat.TERMINE);

        assertThrows(ContratNonModifiableException.class, contrat::demarrer);
        assertThrows(ContratNonModifiableException.class, contrat::terminer);
        assertThrows(ContratNonModifiableException.class, contrat::annuler);
    }

    @Test
    void vehicleTransitionsUseExplicitBusinessExceptions() {
        Vehicule enPanne = vehicule(StatutVehicule.EN_PANNE);
        Vehicule enLocation = vehicule(StatutVehicule.EN_LOCATION);
        Vehicule disponible = vehicule(StatutVehicule.DISPONIBLE);

        assertThrows(VehiculeEnPanneException.class, enPanne::demarrerLocation);
        assertThrows(VehiculeDejaEnLocationException.class, enLocation::demarrerLocation);
        assertThrows(VehiculeEnLocationException.class, enLocation::remettreDisponible);
        assertThrows(VehiculePasEnLocationException.class, disponible::terminerLocation);
    }

    private Contrat contrat(StatutContrat statut) {
        return new Contrat(ContractId.generate(), ClientId.generate(), new Immatriculation("AB-123-CD"),
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 2), statut);
    }

    private Vehicule vehicule(StatutVehicule statut) {
        return new Vehicule(new Immatriculation("AB-123-CD"), "Marque", "Modele", "Essence", "Noir",
                LocalDate.of(2020, 1, 1), statut);
    }
}
