package com.architecture.model.validation;

import com.architecture.exception.ChevauchementLocationException;
import com.architecture.exception.VehiculeEnPanneException;
import com.architecture.model.ClientId;
import com.architecture.model.ContractId;
import com.architecture.model.Contrat;
import com.architecture.model.Immatriculation;
import com.architecture.model.StatutContrat;
import com.architecture.model.StatutVehicule;
import com.architecture.model.Vehicule;
import com.architecture.validation.ContratValidator;
import com.architecture.validation.VehiculeValidator;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ContratValidatorTest {
    private final ContratValidator validator = new ContratValidator(new VehiculeValidator());

    @Test
    void rejectsOverlappingRentalForSameVehicleAndAllowsOtherVehicleOrSeparatePeriod() {
        Contrat existing = contrat("1", "client-1", "AB-123-CD",
                "2026-01-10", "2026-01-15", StatutContrat.EN_ATTENTE);
        Contrat overlapping = contrat("2", "client-2", "AB-123-CD",
                "2026-01-15", "2026-01-20", StatutContrat.EN_ATTENTE);
        Contrat otherVehicle = contrat("3", "client-2", "XY-987-ZT",
                "2026-01-10", "2026-01-20", StatutContrat.EN_ATTENTE);
        Contrat separatePeriod = contrat("4", "client-2", "AB-123-CD",
                "2026-01-16", "2026-01-20", StatutContrat.EN_ATTENTE);

        assertThrows(ChevauchementLocationException.class,
                () -> validator.validerAbsenceChevauchement(overlapping, existing, LocalDate.of(2026, 1, 1)));
        assertDoesNotThrow(() ->
                validator.validerAbsenceChevauchement(otherVehicle, existing, LocalDate.of(2026, 1, 1)));
        assertDoesNotThrow(() ->
                validator.validerAbsenceChevauchement(separatePeriod, existing, LocalDate.of(2026, 1, 1)));
    }

    @Test
    void rejectsRentalOnBrokenVehicle() {
        Contrat contrat = contrat("1", "client-1", "AB-123-CD",
                "2026-01-10", "2026-01-15", StatutContrat.EN_ATTENTE);
        Vehicule enPanne = vehicule(StatutVehicule.EN_PANNE);

        assertThrows(VehiculeEnPanneException.class,
                () -> validator.validerCreation(contrat, enPanne, Optional.empty(), LocalDate.of(2026, 1, 1)));
    }

    @Test
    void overdueContractOccupiesVehicleOnlyUntilToday() {
        Contrat enRetard = contrat("1", "client-1", "AB-123-CD",
                "2026-01-01", "2026-01-05", StatutContrat.EN_RETARD);
        Contrat reservationDemain = contrat("2", "client-2", "AB-123-CD",
                "2026-01-07", "2026-01-09", StatutContrat.EN_ATTENTE);
        Contrat reservationAujourdhui = contrat("3", "client-3", "AB-123-CD",
                "2026-01-06", "2026-01-09", StatutContrat.EN_ATTENTE);

        assertDoesNotThrow(() -> validator.validerAbsenceChevauchement(
                reservationDemain, enRetard, LocalDate.of(2026, 1, 6)));
        assertThrows(ChevauchementLocationException.class, () -> validator.validerAbsenceChevauchement(
                reservationAujourdhui, enRetard, LocalDate.of(2026, 1, 6)));
    }

    @Test
    void creationValidatesOnlyTargetedExistingContract() {
        Contrat nouvelleReservation = contrat("2", "client-2", "AB-123-CD",
                "2026-01-16", "2026-01-20", StatutContrat.EN_ATTENTE);
        Contrat existant = contrat("1", "client-1", "AB-123-CD",
                "2026-01-10", "2026-01-15", StatutContrat.EN_ATTENTE);

        assertDoesNotThrow(() -> validator.validerCreation(
                nouvelleReservation, vehicule(StatutVehicule.DISPONIBLE),
                Optional.of(existant), LocalDate.of(2026, 1, 1)));
        assertDoesNotThrow(() -> validator.validerCreation(
                nouvelleReservation, vehicule(StatutVehicule.DISPONIBLE),
                Optional.empty(), LocalDate.of(2026, 1, 1)));
    }

    private Contrat contrat(String id, String clientId, String vehiculeId,
                            String debut, String fin, StatutContrat statut) {
        return new Contrat(contractId(id), clientId(clientId), new Immatriculation(vehiculeId),
                LocalDate.parse(debut), LocalDate.parse(fin), statut);
    }

    private Vehicule vehicule(StatutVehicule statut) {
        return new Vehicule(new Immatriculation("AB-123-CD"), "Marque", "Modele", "Essence", "Noir",
                LocalDate.of(2020, 1, 1), statut);
    }

    private static ContractId contractId(String libelle) {
        return new ContractId(UUID.nameUUIDFromBytes(("contrat:" + libelle).getBytes(StandardCharsets.UTF_8)));
    }

    private static ClientId clientId(String libelle) {
        return new ClientId(UUID.nameUUIDFromBytes(("client:" + libelle).getBytes(StandardCharsets.UTF_8)));
    }
}
