package com.architecture.validation;

import com.architecture.model.Client;
import com.architecture.model.StatutVehicule;
import com.architecture.model.Vehicule;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ClientAndVehiculeValidatorTest {
    private final ClientValidator clientValidator = new ClientValidator();
    private final VehiculeValidator vehiculeValidator = new VehiculeValidator();

    @Test
    void rejectsDuplicateClientIdentityAndPermit() {
        Client existing = client("1", "Alice", "Martin", "AB123");

        assertThrows(IllegalStateException.class,
                () -> clientValidator.validerUnicite(client("2", "Alice", "Martin", "CD456"), List.of(existing)));
        assertThrows(IllegalStateException.class,
                () -> clientValidator.validerUnicite(client("2", "Bob", "Durand", "ab123"), List.of(existing)));
    }

    @Test
    void allowsUpdatingSameClientAndDistinctClientsWithDifferentPermits() {
        Client existing = client("1", "Alice", "Martin", "AB123");

        assertDoesNotThrow(() -> clientValidator.validerUnicite(
                client("1", "Alice", "Martin", "AB123"), List.of(existing)));
        assertDoesNotThrow(() -> clientValidator.validerUnicite(
                client("2", "Bob", "Durand", "CD456"), List.of(existing)));
    }

    @Test
    void rejectsDuplicateVehicleRegistrationAndAllowsRevalidatingSameInstance() {
        Vehicule existing = vehicule("AB-123-CD", StatutVehicule.DISPONIBLE);

        assertThrows(IllegalStateException.class,
                () -> vehiculeValidator.validerUniciteImmatriculation(
                        vehicule("ab-123-cd", StatutVehicule.DISPONIBLE), List.of(existing)));
        assertDoesNotThrow(() -> vehiculeValidator.validerUniciteImmatriculation(existing, List.of(existing)));
    }

    @Test
    void rejectsVehicleInBreakdownForRental() {
        assertThrows(IllegalStateException.class,
                () -> vehiculeValidator.validerLouable(vehicule("AB-123-CD", StatutVehicule.EN_PANNE)));
    }

    private Client client(String id, String prenom, String nom, String permis) {
        return new Client(id, prenom, nom, LocalDate.of(1990, 1, 1), permis, "1 rue de Paris");
    }

    private Vehicule vehicule(String immatriculation, StatutVehicule statut) {
        return new Vehicule(immatriculation, "Marque", "Modele", "Essence", "Noir",
                LocalDate.of(2020, 1, 1), statut);
    }
}
