package com.architecture.model.validation;

import com.architecture.exception.ClientDejaExistantException;
import com.architecture.exception.PermisDejaUtiliseException;
import com.architecture.exception.VehiculeDejaExistantException;
import com.architecture.exception.VehiculeEnPanneException;
import com.architecture.model.Client;
import com.architecture.model.ClientId;
import com.architecture.model.Immatriculation;
import com.architecture.model.NumPermis;
import com.architecture.model.StatutVehicule;
import com.architecture.model.Vehicule;
import com.architecture.validation.ClientValidator;
import com.architecture.validation.VehiculeValidator;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ClientAndVehiculeValidatorTest {
    private final ClientValidator clientValidator = new ClientValidator();
    private final VehiculeValidator vehiculeValidator = new VehiculeValidator();

    @Test
    void rejectsDuplicateClientIdentityAndPermit() {
        Client existing = client("1", "Alice", "Martin", "AB123");

        assertThrows(ClientDejaExistantException.class,
                () -> clientValidator.validerUnicite(
                        client("2", "Alice", "Martin", "CD456"), Optional.of(existing), Optional.empty()));
        assertThrows(PermisDejaUtiliseException.class,
                () -> clientValidator.validerUnicite(
                        client("2", "Bob", "Durand", "ab123"), Optional.empty(), Optional.of(existing)));
    }

    @Test
    void allowsUpdatingSameClientAndDistinctClientsWithDifferentPermits() {
        Client existing = client("1", "Alice", "Martin", "AB123");

        assertDoesNotThrow(() -> clientValidator.validerUnicite(
                client("1", "Alice", "Martin", "AB123"), Optional.of(existing), Optional.of(existing)));
        assertDoesNotThrow(() -> clientValidator.validerUnicite(
                client("2", "Bob", "Durand", "CD456"), Optional.empty(), Optional.empty()));
    }

    @Test
    void rejectsDuplicateVehicleRegistrationAndAllowsRevalidatingSameInstance() {
        Vehicule existing = vehicule("AB-123-CD", StatutVehicule.DISPONIBLE);

        assertThrows(VehiculeDejaExistantException.class,
                () -> vehiculeValidator.validerUniciteImmatriculation(
                        vehicule("ab-123-cd", StatutVehicule.DISPONIBLE), Optional.of(existing)));
        assertDoesNotThrow(() -> vehiculeValidator.validerUniciteImmatriculation(existing, Optional.of(existing)));
        assertDoesNotThrow(() -> vehiculeValidator.validerUniciteImmatriculation(
                vehicule("XY-987-ZT", StatutVehicule.DISPONIBLE), Optional.of(existing)));
    }

    @Test
    void rejectsVehicleInBreakdownForRental() {
        assertThrows(VehiculeEnPanneException.class,
                () -> vehiculeValidator.validerLouable(vehicule("AB-123-CD", StatutVehicule.EN_PANNE)));
    }

    private Client client(String id, String prenom, String nom, String permis) {
        return new Client(clientId(id), prenom, nom, LocalDate.of(1990, 1, 1), new NumPermis(permis), "1 rue de Paris");
    }

    private Vehicule vehicule(String immatriculation, StatutVehicule statut) {
        return new Vehicule(new Immatriculation(immatriculation), "Marque", "Modele", "Essence", "Noir",
                LocalDate.of(2020, 1, 1), statut);
    }

    private static ClientId clientId(String libelle) {
        return new ClientId(UUID.nameUUIDFromBytes(("client:" + libelle).getBytes(StandardCharsets.UTF_8)));
    }
}
