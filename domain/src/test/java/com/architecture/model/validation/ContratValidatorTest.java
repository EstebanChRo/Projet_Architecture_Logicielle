package com.architecture.model.validation;

import com.architecture.exception.ChevauchementLocationException;
import com.architecture.exception.ClientMineurException;
import com.architecture.exception.VehiculeEnPanneException;
import com.architecture.model.Client;
import com.architecture.model.ClientId;
import com.architecture.model.ContractId;
import com.architecture.model.Contrat;
import com.architecture.model.Immatriculation;
import com.architecture.model.NumPermis;
import com.architecture.model.StatutContrat;
import com.architecture.model.StatutVehicule;
import com.architecture.model.Vehicule;
import com.architecture.validation.ContratValidator;
import com.architecture.validation.VehiculeValidator;
import com.architecture.validation.contrat.DemandeReservation;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ContratValidatorTest {
    private static final LocalDate AUJOURDHUI = LocalDate.of(2026, 1, 1);

    private final ContratValidator validator = new ContratValidator(new VehiculeValidator());

    @Test
    void rejectsOverlappingRentalForSameVehicleAndAllowsOtherVehicleOrSeparatePeriod() {
        Contrat existing = contrat("1", "client-1", "AB-123-CD",
                "2026-01-10", "2026-01-15", StatutContrat.EN_ATTENTE);
        Contrat otherVehicleExisting = contrat("5", "client-1", "XY-987-ZT",
                "2026-01-10", "2026-01-20", StatutContrat.EN_ATTENTE);
        Contrat overlapping = contrat("2", "client-2", "AB-123-CD",
                "2026-01-15", "2026-01-20", StatutContrat.EN_ATTENTE);
        Contrat separatePeriod = contrat("4", "client-2", "AB-123-CD",
                "2026-01-16", "2026-01-20", StatutContrat.EN_ATTENTE);

        assertThrows(ChevauchementLocationException.class,
                () -> validator.validerReservation(demande(overlapping, existing)));
        assertDoesNotThrow(() -> validator.validerReservation(demande(overlapping, otherVehicleExisting)));
        assertDoesNotThrow(() -> validator.validerReservation(demande(separatePeriod, existing)));
    }

    @Test
    void rejectsRentalOnBrokenVehicle() {
        Contrat contrat = contrat("1", "client-1", "AB-123-CD",
                "2026-01-10", "2026-01-15", StatutContrat.EN_ATTENTE);

        assertThrows(VehiculeEnPanneException.class, () -> validator.validerReservation(
                new DemandeReservation(
                        contrat, majeur(contrat), vehicule(StatutVehicule.EN_PANNE), List.of(), AUJOURDHUI)));
    }

    @Test
    void rejectsStartDateInThePast() {
        Contrat contrat = contrat("1", "client-1", "AB-123-CD",
                "2025-12-31", "2026-01-15", StatutContrat.EN_ATTENTE);

        assertThrows(IllegalArgumentException.class, () -> validator.validerReservation(demande(contrat)));
        assertDoesNotThrow(() -> validator.validerReservation(new DemandeReservation(
                contrat, majeur(contrat), vehicule(StatutVehicule.DISPONIBLE), List.of(), LocalDate.of(2025, 12, 31))));
    }

    @Test
    void overdueContractOccupiesVehicleOnlyUntilToday() {
        Contrat enRetard = contrat("1", "client-1", "AB-123-CD",
                "2026-01-01", "2026-01-05", StatutContrat.EN_RETARD);
        Contrat reservationDemain = contrat("2", "client-2", "AB-123-CD",
                "2026-01-07", "2026-01-09", StatutContrat.EN_ATTENTE);
        Contrat reservationAujourdhui = contrat("3", "client-3", "AB-123-CD",
                "2026-01-06", "2026-01-09", StatutContrat.EN_ATTENTE);
        LocalDate sixJanvier = LocalDate.of(2026, 1, 6);

        assertDoesNotThrow(() -> validator.validerReservation(new DemandeReservation(
                reservationDemain, majeur(reservationDemain), vehicule(StatutVehicule.DISPONIBLE),
                List.of(enRetard), sixJanvier)));
        assertThrows(ChevauchementLocationException.class, () -> validator.validerReservation(new DemandeReservation(
                reservationAujourdhui, majeur(reservationAujourdhui), vehicule(StatutVehicule.DISPONIBLE),
                List.of(enRetard), sixJanvier)));
    }

    @Test
    void modifiedContractDoesNotOverlapItsOwnRecord() {
        Contrat enregistre = contrat("1", "client-1", "AB-123-CD",
                "2026-01-10", "2026-01-15", StatutContrat.EN_ATTENTE);
        Contrat modifie = contrat("1", "client-1", "AB-123-CD",
                "2026-01-12", "2026-01-18", StatutContrat.EN_ATTENTE);

        assertDoesNotThrow(() -> validator.validerReservation(demande(modifie, enregistre)));
    }

    @Test
    void stopsAtFirstFailingRuleInChainOrder() {
        Contrat existing = contrat("1", "client-1", "AB-123-CD",
                "2026-01-10", "2026-01-15", StatutContrat.EN_ATTENTE);
        Contrat overlapping = contrat("2", "client-2", "AB-123-CD",
                "2026-01-12", "2026-01-20", StatutContrat.EN_ATTENTE);

        assertThrows(VehiculeEnPanneException.class, () -> validator.validerReservation(new DemandeReservation(
                overlapping, majeur(overlapping), vehicule(StatutVehicule.EN_PANNE), List.of(existing), AUJOURDHUI)));
    }

    @Test
    void requestRejectsVehicleThatDoesNotMatchContract() {
        Contrat contrat = contrat("1", "client-1", "XY-987-ZT",
                "2026-01-10", "2026-01-15", StatutContrat.EN_ATTENTE);

        assertThrows(IllegalArgumentException.class,
                () -> new DemandeReservation(
                        contrat, majeur(contrat), vehicule(StatutVehicule.DISPONIBLE), List.of(), AUJOURDHUI));
    }

    @Test
    void rejectsMinorClientAtReservationDate() {
        Contrat contrat = contrat("1", "client-1", "AB-123-CD",
                "2026-01-10", "2026-01-15", StatutContrat.EN_ATTENTE);
        Client dixHuitAnsDemain = client(contrat, LocalDate.of(2008, 1, 2));

        assertThrows(ClientMineurException.class, () -> validator.validerReservation(new DemandeReservation(
                contrat, dixHuitAnsDemain, vehicule(StatutVehicule.DISPONIBLE), List.of(), AUJOURDHUI)));
    }

    @Test
    void acceptsClientWhoseEighteenthBirthdayIsToday() {
        Contrat contrat = contrat("1", "client-1", "AB-123-CD",
                "2026-01-10", "2026-01-15", StatutContrat.EN_ATTENTE);
        Client dixHuitAnsAujourdhui = client(contrat, LocalDate.of(2008, 1, 1));

        assertDoesNotThrow(() -> validator.validerReservation(new DemandeReservation(
                contrat, dixHuitAnsAujourdhui, vehicule(StatutVehicule.DISPONIBLE), List.of(), AUJOURDHUI)));
    }

    @Test
    void rejectsMinorAtReservationEvenIfAdultWhenRentalStarts() {
        Contrat apresSesDixHuitAns = contrat("1", "client-1", "AB-123-CD",
                "2026-03-01", "2026-03-05", StatutContrat.EN_ATTENTE);
        Client dixHuitAnsEnFevrier = client(apresSesDixHuitAns, LocalDate.of(2008, 2, 1));

        assertThrows(ClientMineurException.class, () -> validator.validerReservation(new DemandeReservation(
                apresSesDixHuitAns, dixHuitAnsEnFevrier, vehicule(StatutVehicule.DISPONIBLE), List.of(), AUJOURDHUI)));
    }

    @Test
    void clientBornOnLeapDayBecomesAdultOnFirstOfMarch() {
        Contrat contrat = contrat("1", "client-1", "AB-123-CD",
                "2026-03-10", "2026-03-15", StatutContrat.EN_ATTENTE);
        Client neUn29Fevrier = client(contrat, LocalDate.of(2008, 2, 29));

        assertThrows(ClientMineurException.class, () -> validator.validerReservation(new DemandeReservation(
                contrat, neUn29Fevrier, vehicule(StatutVehicule.DISPONIBLE), List.of(), LocalDate.of(2026, 2, 28))));
        assertDoesNotThrow(() -> validator.validerReservation(new DemandeReservation(
                contrat, neUn29Fevrier, vehicule(StatutVehicule.DISPONIBLE), List.of(), LocalDate.of(2026, 3, 1))));
    }

    @Test
    void requestRejectsClientThatDoesNotMatchContract() {
        Contrat contrat = contrat("1", "client-1", "AB-123-CD",
                "2026-01-10", "2026-01-15", StatutContrat.EN_ATTENTE);
        Contrat autre = contrat("2", "client-2", "AB-123-CD",
                "2026-01-10", "2026-01-15", StatutContrat.EN_ATTENTE);

        assertThrows(IllegalArgumentException.class, () -> new DemandeReservation(
                contrat, majeur(autre), vehicule(StatutVehicule.DISPONIBLE), List.of(), AUJOURDHUI));
    }

    private DemandeReservation demande(Contrat contrat, Contrat... contratsDuVehicule) {
        return new DemandeReservation(contrat, majeur(contrat), vehicule(StatutVehicule.DISPONIBLE),
                List.of(contratsDuVehicule), AUJOURDHUI);
    }

    private Contrat contrat(String id, String clientId, String vehiculeId,
                            String debut, String fin, StatutContrat statut) {
        return new Contrat(contractId(id), clientId(clientId), new Immatriculation(vehiculeId),
                LocalDate.parse(debut), LocalDate.parse(fin), statut);
    }

    private Client majeur(Contrat contrat) {
        return client(contrat, LocalDate.of(1990, 1, 1));
    }

    private Client client(Contrat contrat, LocalDate dateNaissance) {
        return new Client(contrat.getClientId(), "Prénom", "Nom", dateNaissance,
                new NumPermis("AB123"), "1 rue de Paris");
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
