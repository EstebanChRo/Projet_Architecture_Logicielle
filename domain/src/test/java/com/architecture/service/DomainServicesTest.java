package com.architecture.service;

import com.architecture.event.VehiculeEnPanneEvent;
import com.architecture.exception.ClientAvecContratsActifsException;
import com.architecture.exception.ChevauchementLocationException;
import com.architecture.exception.ClientMineurException;
import com.architecture.exception.ContratNonModifiableException;
import com.architecture.exception.RessourceIntrouvableException;
import com.architecture.exception.VehiculeAvecContratsActifsException;
import com.architecture.exception.VehiculeEnPanneException;
import com.architecture.exception.VehiculeEnLocationException;
import com.architecture.model.Client;
import com.architecture.model.ClientId;
import com.architecture.model.ContractId;
import com.architecture.model.Contrat;
import com.architecture.model.Immatriculation;
import com.architecture.model.NumPermis;
import com.architecture.model.StatutContrat;
import com.architecture.model.StatutVehicule;
import com.architecture.model.Vehicule;
import com.architecture.port.out.ClientPersistenceProvider;
import com.architecture.port.out.ContratPersistenceProvider;
import com.architecture.port.out.VehiculePersistenceProvider;
import com.architecture.port.out.VehiculeStatutEventPublisher;
import com.architecture.validation.ClientValidator;
import com.architecture.validation.ContratValidator;
import com.architecture.validation.VehiculeValidator;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DomainServicesTest {
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-03-15T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void clientCreateGeneratesIdAndChecksUniqueness() {
        TestData data = new TestData();
        Client input = data.client(ClientId.generate(), "Alice", "Martin", "AB123");

        Client created = data.clientService().create(input);

        assertNotEquals(input.getId(), created.getId());
        assertEquals(created, data.clients.findById(created.getId()).orElseThrow());
    }

    @Test
    void vehicleCreateRejectsVehicleAlreadyOnRent() {
        TestData data = new TestData();
        Vehicule vehicle = data.vehicle(StatutVehicule.EN_LOCATION);

        assertThrows(VehiculeEnLocationException.class, () -> data.vehicleService().create(vehicle));
        assertEquals(List.of(), data.vehicles.findAll());
    }

    @Test
    void vehicleCreateUsesCreateOperation() {
        TestData data = new TestData();
        Vehicule vehicle = data.vehicle(StatutVehicule.DISPONIBLE);

        assertEquals(vehicle, data.vehicleService().create(vehicle));
        assertEquals(1, data.vehicles.createCalls);
        assertEquals(0, data.vehicles.saveCalls);
    }

    @Test
    void clientReadAndUpdateRejectMissingClient() {
        TestData data = new TestData();
        Client input = data.client(ClientId.generate(), "Alice", "Martin", "AB123");

        assertThrows(RessourceIntrouvableException.class,
                () -> data.clientService().read(input.getId()));
        assertThrows(RessourceIntrouvableException.class,
                () -> data.clientService().update(input));
    }

    @Test
    void clientServiceRejectsBirthDatesAfterInjectedClockDate() {
        TestData data = new TestData();
        Client futureClient = new Client(
                ClientId.generate(), "Alice", "Martin", LocalDate.of(2026, 3, 16),
                new NumPermis("AB123"), "1 rue de Paris");

        assertThrows(IllegalArgumentException.class, () -> data.clientService().create(futureClient));
        assertEquals(List.of(), data.clients.findAll());

        Client existing = data.client(ClientId.generate(), "Bob", "Durand", "CD456");
        data.clients.save(existing);
        Client futureUpdate = new Client(
                existing.getId(), "Alice", "Martin", LocalDate.of(2026, 3, 16),
                new NumPermis("EF789"), "2 rue de Paris");

        assertThrows(IllegalArgumentException.class, () -> data.clientService().update(futureUpdate));
        assertEquals(existing.getDateNaissance(),
                data.clients.findById(existing.getId()).orElseThrow().getDateNaissance());
        assertEquals("Bob", data.clients.findById(existing.getId()).orElseThrow().getPrenom());
    }

    @Test
    void clientDeleteRejectsClientsWithActiveContracts() {
        for (StatutContrat statut : List.of(
                StatutContrat.EN_ATTENTE, StatutContrat.EN_COURS, StatutContrat.EN_RETARD)) {
            TestData data = new TestData();
            Client client = data.client(ClientId.generate(), "Alice", "Martin", "AB123");
            data.clients.save(client);
            data.contracts.save(data.contract(
                    "client-active-" + statut, new Immatriculation("AB-123-CD"), statut,
                    LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 20), client.getId()));

            assertThrows(ClientAvecContratsActifsException.class,
                    () -> data.clientService().delete(client.getId()));
            assertEquals(client, data.clients.findById(client.getId()).orElseThrow());
        }
    }

    @Test
    void vehicleUpdatePreservesStatusAndDeleteRejectsActiveContracts() {
        TestData data = new TestData();
        Vehicule existing = data.vehicle(StatutVehicule.DISPONIBLE);
        data.vehicles.save(existing);
        Vehicule modified = data.vehicle(existing.getImmatriculation(), StatutVehicule.EN_PANNE, "Nouveau modèle");

        Vehicule updated = data.vehicleService().update(modified);

        assertEquals(StatutVehicule.DISPONIBLE, updated.getStatut());
        assertEquals("Nouveau modèle", updated.getModele());

        data.contracts.save(data.contract(
                "contrat-actif", existing.getImmatriculation(), StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 20), LocalDate.of(2026, 3, 25)));
        assertThrows(VehiculeAvecContratsActifsException.class,
                () -> data.vehicleService().delete(existing.getImmatriculation()));
    }

    @Test
    void vehicleDeleteRejectsVehicleCurrentlyOnRent() {
        TestData data = new TestData();
        Vehicule vehicle = data.vehicle(StatutVehicule.EN_LOCATION);
        data.vehicles.save(vehicle);

        assertThrows(VehiculeEnLocationException.class,
                () -> data.vehicleService().delete(vehicle.getImmatriculation()));
    }

    @Test
    void vehicleServiceRejectsAcquisitionDatesAfterInjectedClockDate() {
        TestData data = new TestData();
        Vehicule futureVehicle = new Vehicule(
                new Immatriculation("AB-123-CD"), "Marque", "Modèle", "Essence", "Noir",
                LocalDate.of(2026, 3, 16), StatutVehicule.DISPONIBLE);

        assertThrows(IllegalArgumentException.class, () -> data.vehicleService().create(futureVehicle));
        assertEquals(List.of(), data.vehicles.findAll());

        Vehicule existing = data.vehicle(StatutVehicule.DISPONIBLE);
        data.vehicles.save(existing);
        Vehicule futureUpdate = new Vehicule(
                existing.getImmatriculation(), "Nouvelle marque", "Nouveau modèle", "Diesel", "Bleu",
                LocalDate.of(2026, 3, 16), StatutVehicule.DISPONIBLE);

        assertThrows(IllegalArgumentException.class, () -> data.vehicleService().update(futureUpdate));
        assertEquals("Marque", existing.getMarque());
        assertEquals("Modèle", existing.getModele());
        assertEquals(LocalDate.of(2020, 1, 1), existing.getdateAcquisition());
    }

    @Test
    void declaringVehicleDamagedPersistsBeforePublishingEvent() {
        TestData data = new TestData();
        Vehicule vehicle = data.vehicle(StatutVehicule.EN_LOCATION);
        data.vehicles.save(vehicle);
        Contrat pending = data.contract(
                "pending-damaged-vehicle", vehicle.getImmatriculation(), StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 15), LocalDate.of(2026, 3, 18));
        Contrat running = data.contract(
                "running-damaged-vehicle", vehicle.getImmatriculation(), StatutContrat.EN_COURS,
                LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 15));
        Immatriculation otherVehicleId = new Immatriculation("XY-987-ZT");
        Contrat otherVehiclePending = data.contract(
                "other-pending-damaged-vehicle", otherVehicleId, StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 15), LocalDate.of(2026, 3, 18));
        data.contracts.save(pending);
        data.contracts.save(running);
        data.contracts.save(otherVehiclePending);

        Vehicule damaged = data.vehicleService().declareDamaged(vehicle.getImmatriculation());

        assertEquals(StatutVehicule.EN_PANNE, damaged.getStatut());
        // L'annulation est déléguée à la réaction à l'événement (ContractUseCase).
        assertEquals(StatutContrat.EN_ATTENTE, pending.getStatutContrat());
        assertEquals(StatutContrat.EN_COURS, running.getStatutContrat());
        assertEquals(StatutContrat.EN_ATTENTE, otherVehiclePending.getStatutContrat());
        assertEquals(List.of(new VehiculeEnPanneEvent(
                vehicle.getImmatriculation(), StatutVehicule.EN_LOCATION, CLOCK.instant())),
                data.eventPublisher.events);
        assertEquals(List.of(StatutVehicule.EN_PANNE), data.eventPublisher.statusAtPublication);
    }

    @Test
    void declaringAlreadyDamagedVehicleIsIdempotent() {
        TestData data = new TestData();
        Vehicule vehicle = data.vehicle(StatutVehicule.EN_PANNE);
        data.vehicles.save(vehicle);
        int saveCalls = data.vehicles.saveCalls;

        data.vehicleService().declareDamaged(vehicle.getImmatriculation());

        assertEquals(saveCalls, data.vehicles.saveCalls);
        assertEquals(List.of(), data.eventPublisher.events);
    }

    @Test
    void repairingVehicleWithRunningOrLateContractKeepsItOnRent() {
        for (StatutContrat statut : List.of(StatutContrat.EN_COURS, StatutContrat.EN_RETARD)) {
            TestData data = new TestData();
            Vehicule vehicle = data.vehicle(StatutVehicule.EN_PANNE);
            data.vehicles.save(vehicle);
            data.contracts.save(data.contract(
                    "repair-active-" + statut, vehicle.getImmatriculation(), statut,
                    LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 20)));

            Vehicule repaired = data.vehicleService().declareRepaired(vehicle.getImmatriculation());

            assertEquals(StatutVehicule.EN_LOCATION, repaired.getStatut());
        }
    }

    @Test
    void contractCreateGeneratesIdAndStartsPending() {
        TestData data = new TestData();
        Client client = data.client(ClientId.generate(), "Alice", "Martin", "AB123");
        data.clients.save(client);
        Vehicule vehicle = data.vehicle(StatutVehicule.DISPONIBLE);
        data.vehicles.save(vehicle);
        Contrat input = data.contract(
                "input", vehicle.getImmatriculation(), StatutContrat.EN_COURS,
                LocalDate.of(2026, 3, 20), LocalDate.of(2026, 3, 22), client.getId());

        Contrat created = data.contractService().create(input);

        assertNotEquals(input.getId(), created.getId());
        assertEquals(StatutContrat.EN_ATTENTE, created.getStatutContrat());
    }

    @Test
    void contractCreateAndUpdateLockTheBookedVehicleBeforeCheckingOverlaps() {
        TestData data = new TestData();
        Client client = data.client(ClientId.generate(), "Alice", "Martin", "AB123");
        data.clients.save(client);
        Vehicule first = data.vehicle(StatutVehicule.DISPONIBLE);
        Vehicule second = data.vehicle(new Immatriculation("XY-987-ZT"), StatutVehicule.DISPONIBLE, "Modèle");
        data.vehicles.save(first);
        data.vehicles.save(second);

        Contrat created = data.contractService().create(data.contract(
                "input", first.getImmatriculation(), StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 20), LocalDate.of(2026, 3, 22), client.getId()));
        assertEquals(List.of(first.getImmatriculation()), data.vehicles.locks);
        assertEquals(List.of(0), data.vehicles.contractsSavedWhenLocked);

        Contrat movedToSecondVehicle = new Contrat(created.getId(), client.getId(), second.getImmatriculation(),
                LocalDate.of(2026, 3, 20), LocalDate.of(2026, 3, 22), StatutContrat.EN_ATTENTE);
        data.contractService().update(movedToSecondVehicle);
        assertEquals(List.of(first.getImmatriculation(), second.getImmatriculation()), data.vehicles.locks);

        Contrat overlapping = data.contract(
                "overlap", second.getImmatriculation(), StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 21), LocalDate.of(2026, 3, 23), client.getId());
        assertThrows(ChevauchementLocationException.class, () -> data.contractService().create(overlapping));
        assertEquals(second.getImmatriculation(), data.vehicles.locks.getLast());
    }

    @Test
    void contractCreateAndUpdateRejectStartDatesBeforeInjectedClockDate() {
        TestData data = new TestData();
        Client client = data.client(ClientId.generate(), "Alice", "Martin", "AB123");
        data.clients.save(client);
        Vehicule vehicle = data.vehicle(StatutVehicule.DISPONIBLE);
        data.vehicles.save(vehicle);
        int saveCalls = data.contracts.saveCalls;

        Contrat datePasse = data.contract(
                "past-create", vehicle.getImmatriculation(), StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 14), LocalDate.of(2026, 3, 16), client.getId());
        assertThrows(IllegalArgumentException.class, () -> data.contractService().create(datePasse));
        assertEquals(saveCalls, data.contracts.saveCalls);

        Contrat existing = data.contract(
                "past-update", vehicle.getImmatriculation(), StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 20), LocalDate.of(2026, 3, 22), client.getId());
        data.contracts.save(existing);
        saveCalls = data.contracts.saveCalls;
        Contrat update = data.contract(
                "past-update", vehicle.getImmatriculation(), StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 14), LocalDate.of(2026, 3, 22), client.getId());

        assertThrows(IllegalArgumentException.class, () -> data.contractService().update(update));
        assertEquals(LocalDate.of(2026, 3, 20), existing.getDateDebut());
        assertEquals(saveCalls, data.contracts.saveCalls);
    }

    @Test
    void contractCreateAndUpdateRejectClientWhoIsMinorOnReservationDay() {
        TestData data = new TestData();
        Client adulte = data.client(ClientId.generate(), "Alice", "Martin", "AB123");
        Client mineur = new Client(ClientId.generate(), "Léo", "Martin", LocalDate.of(2008, 3, 16),
                new NumPermis("CD456"), "1 rue de Paris");
        data.clients.save(adulte);
        data.clients.save(mineur);
        Vehicule vehicle = data.vehicle(StatutVehicule.DISPONIBLE);
        data.vehicles.save(vehicle);
        int saveCalls = data.contracts.saveCalls;

        assertThrows(ClientMineurException.class, () -> data.contractService().create(data.contract(
                "minor-create", vehicle.getImmatriculation(), StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 20), LocalDate.of(2026, 3, 22), mineur.getId())));
        assertEquals(saveCalls, data.contracts.saveCalls);

        Contrat reserve = data.contractService().create(data.contract(
                "adult-create", vehicle.getImmatriculation(), StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 20), LocalDate.of(2026, 3, 22), adulte.getId()));
        saveCalls = data.contracts.saveCalls;
        Contrat transfereAuMineur = new Contrat(reserve.getId(), mineur.getId(), vehicle.getImmatriculation(),
                LocalDate.of(2026, 3, 20), LocalDate.of(2026, 3, 22), StatutContrat.EN_ATTENTE);

        assertThrows(ClientMineurException.class, () -> data.contractService().update(transfereAuMineur));
        assertEquals(saveCalls, data.contracts.saveCalls);
    }

    @Test
    void contractCreateRejectsMissingClientAndOverlappingVehiclePeriod() {
        TestData data = new TestData();
        Vehicule vehicle = data.vehicle(StatutVehicule.DISPONIBLE);
        data.vehicles.save(vehicle);
        Contrat missingClient = data.contract(
                "missing-client", vehicle.getImmatriculation(), StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 20), LocalDate.of(2026, 3, 22), ClientId.generate());
        assertThrows(RessourceIntrouvableException.class,
                () -> data.contractService().create(missingClient));

        Client client = data.client(ClientId.generate(), "Alice", "Martin", "AB123");
        data.clients.save(client);
        data.contracts.save(data.contract(
                "existing", vehicle.getImmatriculation(), StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 21), LocalDate.of(2026, 3, 23), client.getId()));

        assertThrows(ChevauchementLocationException.class,
                () -> data.contractService().create(data.contract(
                        "overlap", vehicle.getImmatriculation(), StatutContrat.EN_ATTENTE,
                        LocalDate.of(2026, 3, 20), LocalDate.of(2026, 3, 22), client.getId())));
    }

    @Test
    void contractCreateTreatsOverdueRentalAsOccupyingVehicleThroughToday() {
        TestData data = new TestData();
        Client client = data.client(ClientId.generate(), "Alice", "Martin", "AB123");
        data.clients.save(client);
        Vehicule vehicle = data.vehicle(StatutVehicule.DISPONIBLE);
        data.vehicles.save(vehicle);
        data.contracts.save(data.contract(
                "late", vehicle.getImmatriculation(), StatutContrat.EN_RETARD,
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 14), client.getId()));

        assertThrows(ChevauchementLocationException.class,
                () -> data.contractService().create(data.contract(
                        "today", vehicle.getImmatriculation(), StatutContrat.EN_ATTENTE,
                        LocalDate.of(2026, 3, 15), LocalDate.of(2026, 3, 17), client.getId())));
    }

    @Test
    void contractUpdateChangesDetailsButKeepsStatusAndRejectsBrokenVehicle() {
        TestData data = new TestData();
        Client initialClient = data.client(ClientId.generate(), "Alice", "Martin", "AB123");
        Client replacementClient = data.client(ClientId.generate(), "Bob", "Durand", "CD456");
        data.clients.save(initialClient);
        data.clients.save(replacementClient);
        Vehicule available = data.vehicle(StatutVehicule.DISPONIBLE);
        data.vehicles.save(available);
        Contrat existing = data.contract(
                "existing", available.getImmatriculation(), StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 20), LocalDate.of(2026, 3, 22), initialClient.getId());
        data.contracts.save(existing);

        Contrat update = data.contract(
                "existing", available.getImmatriculation(), StatutContrat.ANNULE,
                LocalDate.of(2026, 3, 24), LocalDate.of(2026, 3, 26), replacementClient.getId());
        Contrat updated = data.contractService().update(update);
        assertEquals(replacementClient.getId(), updated.getClientId());
        assertEquals(LocalDate.of(2026, 3, 24), updated.getDateDebut());
        assertEquals(StatutContrat.EN_ATTENTE, updated.getStatutContrat());

        Vehicule broken = data.vehicle(new Immatriculation("XY-987-ZT"), StatutVehicule.EN_PANNE, "Modèle");
        data.vehicles.save(broken);
        Contrat brokenVehicleUpdate = data.contract(
                "existing", broken.getImmatriculation(), StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 24), LocalDate.of(2026, 3, 26), replacementClient.getId());
        assertThrows(VehiculeEnPanneException.class,
                () -> data.contractService().update(brokenVehicleUpdate));
    }

    @Test
    void contractUpdateExcludesItselfFromOverlapSearchAndRejectsOtherOverlaps() {
        TestData data = new TestData();
        Client client = data.client(ClientId.generate(), "Alice", "Martin", "AB123");
        data.clients.save(client);
        Vehicule vehicle = data.vehicle(StatutVehicule.DISPONIBLE);
        data.vehicles.save(vehicle);
        Contrat existing = data.contract(
                "existing", vehicle.getImmatriculation(), StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 20), LocalDate.of(2026, 3, 22), client.getId());
        data.contracts.save(existing);

        assertEquals(existing.getId(), data.contractService().update(existing).getId());

        data.contracts.save(data.contract(
                "other", vehicle.getImmatriculation(), StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 25), LocalDate.of(2026, 3, 28), client.getId()));
        assertThrows(ChevauchementLocationException.class,
                () -> data.contractService().update(data.contract(
                        "existing", vehicle.getImmatriculation(), StatutContrat.EN_ATTENTE,
                        LocalDate.of(2026, 3, 27), LocalDate.of(2026, 3, 29), client.getId())));
    }

    @Test
    void contractStartAndFinishUpdateVehicleAndContractTogether() {
        TestData data = new TestData();
        Client client = data.client(ClientId.generate(), "Alice", "Martin", "AB123");
        data.clients.save(client);
        Vehicule vehicle = data.vehicle(StatutVehicule.DISPONIBLE);
        data.vehicles.save(vehicle);
        Contrat contract = data.contract(
                "contract", vehicle.getImmatriculation(), StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 15), LocalDate.of(2026, 3, 22), client.getId());
        data.contracts.save(contract);

        Contrat started = data.contractService().start(contract.getId());
        assertEquals(StatutContrat.EN_COURS, started.getStatutContrat());
        assertEquals(StatutVehicule.EN_LOCATION,
                data.vehicles.findByImmatriculation(vehicle.getImmatriculation()).orElseThrow().getStatut());

        Contrat finished = data.contractService().finish(contract.getId());
        assertEquals(StatutContrat.TERMINE, finished.getStatutContrat());
        assertEquals(StatutVehicule.DISPONIBLE,
                data.vehicles.findByImmatriculation(vehicle.getImmatriculation()).orElseThrow().getStatut());
    }

    @Test
    void contractStartAndFinishValidateBeforeMutatingOrSaving() {
        TestData data = new TestData();
        Vehicule broken = data.vehicle(StatutVehicule.EN_PANNE);
        data.vehicles.save(broken);
        Contrat pending = data.contract(
                "start-broken", broken.getImmatriculation(), StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 15), LocalDate.of(2026, 3, 22));
        data.contracts.save(pending);
        int contractSaveCalls = data.contracts.saveCalls;
        int vehicleSaveCalls = data.vehicles.saveCalls;

        assertThrows(VehiculeEnPanneException.class,
                () -> data.contractService().start(pending.getId()));

        assertEquals(StatutContrat.EN_ATTENTE, pending.getStatutContrat());
        assertEquals(StatutVehicule.EN_PANNE, broken.getStatut());
        assertEquals(contractSaveCalls, data.contracts.saveCalls);
        assertEquals(vehicleSaveCalls, data.vehicles.saveCalls);

        Vehicule onRent = data.vehicle(StatutVehicule.EN_LOCATION);
        data.vehicles.save(onRent);
        Contrat invalidToFinish = data.contract(
                "finish-pending", onRent.getImmatriculation(), StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 20), LocalDate.of(2026, 3, 22));
        data.contracts.save(invalidToFinish);
        contractSaveCalls = data.contracts.saveCalls;
        vehicleSaveCalls = data.vehicles.saveCalls;

        assertThrows(ContratNonModifiableException.class,
                () -> data.contractService().finish(invalidToFinish.getId()));

        assertEquals(StatutContrat.EN_ATTENTE, invalidToFinish.getStatutContrat());
        assertEquals(StatutVehicule.EN_LOCATION, onRent.getStatut());
        assertEquals(contractSaveCalls, data.contracts.saveCalls);
        assertEquals(vehicleSaveCalls, data.vehicles.saveCalls);
    }

    @Test
    void contractStartRejectsDatesOutsideContractPeriodWithoutMutationOrSaving() {
        for (LocalDate[] periode : List.of(
                new LocalDate[] { LocalDate.of(2026, 3, 16), LocalDate.of(2026, 3, 22) },
                new LocalDate[] { LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 14) })) {
            TestData data = new TestData();
            Vehicule vehicle = data.vehicle(StatutVehicule.DISPONIBLE);
            data.vehicles.save(vehicle);
            Contrat pending = data.contract(
                    "out-of-period-" + periode[0], vehicle.getImmatriculation(), StatutContrat.EN_ATTENTE,
                    periode[0], periode[1]);
            data.contracts.save(pending);
            int contractSaveCalls = data.contracts.saveCalls;
            int vehicleSaveCalls = data.vehicles.saveCalls;

            assertThrows(ContratNonModifiableException.class,
                    () -> data.contractService().start(pending.getId()));

            assertEquals(StatutContrat.EN_ATTENTE, pending.getStatutContrat());
            assertEquals(StatutVehicule.DISPONIBLE, vehicle.getStatut());
            assertEquals(contractSaveCalls, data.contracts.saveCalls);
            assertEquals(vehicleSaveCalls, data.vehicles.saveCalls);
        }
    }

    @Test
    void contractFinishAllowsBrokenVehicleAndLeavesItBroken() {
        for (StatutContrat statut : List.of(StatutContrat.EN_COURS, StatutContrat.EN_RETARD)) {
            TestData data = new TestData();
            Vehicule vehicle = data.vehicle(StatutVehicule.EN_PANNE);
            data.vehicles.save(vehicle);
            Contrat contract = data.contract(
                    "broken-finish-" + statut, vehicle.getImmatriculation(), statut,
                    LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 20));
            data.contracts.save(contract);

            Contrat finished = data.contractService().finish(contract.getId());

            assertEquals(StatutContrat.TERMINE, finished.getStatutContrat());
            assertEquals(StatutVehicule.EN_PANNE, vehicle.getStatut());
        }
    }

    @Test
    void contractDeleteRejectsRunningContractAndAllowsPendingOne() {
        TestData data = new TestData();
        Contrat running = data.contract(
                "running", new Immatriculation("AB-123-CD"), StatutContrat.EN_COURS,
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 2));
        data.contracts.save(running);
        assertThrows(ContratNonModifiableException.class,
                () -> data.contractService().delete(running.getId()));

        Contrat overdue = data.contract(
                "overdue", new Immatriculation("CD-456-EF"), StatutContrat.EN_RETARD,
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 2));
        data.contracts.save(overdue);
        assertThrows(ContratNonModifiableException.class,
                () -> data.contractService().delete(overdue.getId()));

        Contrat pending = data.contract(
                "pending", new Immatriculation("XY-987-ZT"), StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 2));
        data.contracts.save(pending);
        data.contractService().delete(pending.getId());
        assertEquals(Optional.empty(), data.contracts.findById(pending.getId()));
    }

    @Test
    void marksOnlyExpiredRunningContractsLateUsingInjectedClock() {
        TestData data = new TestData();
        Contrat expired = data.contract(
                "expired", new Immatriculation("AB-123-CD"), StatutContrat.EN_COURS,
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 14));
        Contrat endingToday = data.contract(
                "today", new Immatriculation("XY-987-ZT"), StatutContrat.EN_COURS,
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 15));
        data.contracts.save(expired);
        data.contracts.save(endingToday);

        List<Contrat> updated = data.contractService().markLateContracts();

        assertEquals(List.of(expired), updated);
        assertEquals(StatutContrat.EN_RETARD, expired.getStatutContrat());
        assertEquals(StatutContrat.EN_COURS, endingToday.getStatutContrat());
    }

    @Test
    void cancelContractsWithUnreturnedVehicleCancelsOnlyBlockedStartedBookings() {
        TestData data = new TestData();
        Immatriculation overdueVehicleId = new Immatriculation("AB-123-CD");
        Immatriculation otherVehicleId = new Immatriculation("XY-987-ZT");
        Contrat overdue = data.contract(
                "overdue-booking", overdueVehicleId, StatutContrat.EN_RETARD,
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 14));
        Contrat startedPending = data.contract(
                "started-pending-booking", overdueVehicleId, StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 15), LocalDate.of(2026, 3, 17));
        Contrat futurePending = data.contract(
                "future-pending-booking", overdueVehicleId, StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 16), LocalDate.of(2026, 3, 18));
        Contrat otherVehiclePending = data.contract(
                "other-vehicle-pending-booking", otherVehicleId, StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 15), LocalDate.of(2026, 3, 17));
        data.contracts.save(overdue);
        data.contracts.save(startedPending);
        data.contracts.save(futurePending);
        data.contracts.save(otherVehiclePending);

        List<Contrat> cancelled = data.contractService().cancelContractsWithUnreturnedVehicle();

        assertEquals(List.of(startedPending), cancelled);
        assertEquals(StatutContrat.ANNULE, startedPending.getStatutContrat());
        assertEquals(StatutContrat.EN_ATTENTE, futurePending.getStatutContrat());
        assertEquals(StatutContrat.EN_ATTENTE, otherVehiclePending.getStatutContrat());
        assertEquals(List.of(), data.contractService().cancelContractsWithUnreturnedVehicle());
    }

    @Test
    void cancelExpiredPendingContractsCancelsOnlyBookingsWhosePeriodIsOver() {
        TestData data = new TestData();
        Immatriculation vehicleId = new Immatriculation("AB-123-CD");
        Contrat expired = data.contract(
                "expired-pending", vehicleId, StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 5));
        Contrat endedYesterday = data.contract(
                "pending-ended-yesterday", new Immatriculation("XY-987-ZT"), StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 14));
        Contrat endsToday = data.contract(
                "pending-ends-today", vehicleId, StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 12), LocalDate.of(2026, 3, 15));
        Contrat future = data.contract(
                "future-pending", vehicleId, StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 20), LocalDate.of(2026, 3, 25));
        Contrat runningPastEnd = data.contract(
                "running-past-end", vehicleId, StatutContrat.EN_COURS,
                LocalDate.of(2026, 3, 6), LocalDate.of(2026, 3, 8));
        List.of(expired, endedYesterday, endsToday, future, runningPastEnd).forEach(data.contracts::save);

        List<Contrat> cancelled = data.contractService().cancelExpiredPendingContracts();

        assertEquals(Set.of(expired, endedYesterday), Set.copyOf(cancelled));
        assertEquals(StatutContrat.ANNULE, expired.getStatutContrat());
        assertEquals(StatutContrat.ANNULE, endedYesterday.getStatutContrat());
        assertEquals(StatutContrat.EN_ATTENTE, endsToday.getStatutContrat());
        assertEquals(StatutContrat.EN_ATTENTE, future.getStatutContrat());
        assertEquals(StatutContrat.EN_COURS, runningPastEnd.getStatutContrat());
        assertEquals(List.of(), data.contractService().cancelExpiredPendingContracts());
    }

    @Test
    void clientWithOnlyAnExpiredBookingCanBeDeletedOnceItIsCancelled() {
        TestData data = new TestData();
        Client client = data.client(ClientId.generate(), "Alice", "Martin", "AB123");
        data.clients.save(client);
        data.contracts.save(data.contract(
                "no-show", new Immatriculation("AB-123-CD"), StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 5), client.getId()));

        assertThrows(ClientAvecContratsActifsException.class,
                () -> data.clientService().delete(client.getId()));

        data.contractService().cancelExpiredPendingContracts();
        data.clientService().delete(client.getId());

        assertEquals(Optional.empty(), data.clients.findById(client.getId()));
    }

    @Test
    void cancelPendingContractsOfDamagedVehicleCancelsOnlyItsPendingContracts() {
        TestData data = new TestData();
        Vehicule vehicle = data.vehicle(StatutVehicule.EN_PANNE);
        data.vehicles.save(vehicle);
        Contrat pending = data.contract(
                "pending-of-damaged", vehicle.getImmatriculation(), StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 20), LocalDate.of(2026, 3, 25));
        Contrat running = data.contract(
                "running-of-damaged", vehicle.getImmatriculation(), StatutContrat.EN_COURS,
                LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 18));
        Contrat late = data.contract(
                "late-of-damaged", vehicle.getImmatriculation(), StatutContrat.EN_RETARD,
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 5));
        Contrat finished = data.contract(
                "finished-of-damaged", vehicle.getImmatriculation(), StatutContrat.TERMINE,
                LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 5));
        Contrat otherVehiclePending = data.contract(
                "pending-of-other", new Immatriculation("XY-987-ZT"), StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 20), LocalDate.of(2026, 3, 25));
        List.of(pending, running, late, finished, otherVehiclePending).forEach(data.contracts::save);

        List<Contrat> cancelled = data.contractService()
                .cancelPendingContractsOfDamagedVehicle(vehicle.getImmatriculation());

        assertEquals(List.of(pending), cancelled);
        assertEquals(StatutContrat.ANNULE, pending.getStatutContrat());
        assertEquals(StatutContrat.EN_COURS, running.getStatutContrat());
        assertEquals(StatutContrat.EN_RETARD, late.getStatutContrat());
        assertEquals(StatutContrat.TERMINE, finished.getStatutContrat());
        assertEquals(StatutContrat.EN_ATTENTE, otherVehiclePending.getStatutContrat());
        assertEquals(List.of(), data.contractService()
                .cancelPendingContractsOfDamagedVehicle(vehicle.getImmatriculation()));
    }

    @Test
    void cancelPendingContractsOfDamagedVehicleIgnoresVehicleNoLongerDamaged() {
        TestData data = new TestData();
        Vehicule vehicle = data.vehicle(StatutVehicule.DISPONIBLE);
        data.vehicles.save(vehicle);
        Contrat pending = data.contract(
                "pending-of-repaired", vehicle.getImmatriculation(), StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 20), LocalDate.of(2026, 3, 25));
        data.contracts.save(pending);

        List<Contrat> cancelled = data.contractService()
                .cancelPendingContractsOfDamagedVehicle(vehicle.getImmatriculation());

        assertEquals(List.of(), cancelled);
        assertEquals(StatutContrat.EN_ATTENTE, pending.getStatutContrat());
    }

    @Test
    void cancelPendingContractsOfDamagedVehicleRejectsUnknownVehicle() {
        TestData data = new TestData();

        assertThrows(RessourceIntrouvableException.class, () -> data.contractService()
                .cancelPendingContractsOfDamagedVehicle(new Immatriculation("AB-123-CD")));
    }

    @Test
    void cancelPendingContractsOfDamagedVehiclesCatchesUpOnlyPendingContractsOfDamagedVehicles() {
        TestData data = new TestData();
        Vehicule damaged = data.vehicle(StatutVehicule.EN_PANNE);
        Vehicule available = data.vehicle(new Immatriculation("XY-987-ZT"), StatutVehicule.DISPONIBLE, "Modèle");
        data.vehicles.save(damaged);
        data.vehicles.save(available);
        Contrat pendingOfDamaged = data.contract(
                "sweep-pending-damaged", damaged.getImmatriculation(), StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 20), LocalDate.of(2026, 3, 25));
        Contrat otherPendingOfDamaged = data.contract(
                "sweep-other-pending-damaged", damaged.getImmatriculation(), StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 5));
        Contrat runningOfDamaged = data.contract(
                "sweep-running-damaged", damaged.getImmatriculation(), StatutContrat.EN_COURS,
                LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 18));
        Contrat pendingOfAvailable = data.contract(
                "sweep-pending-available", available.getImmatriculation(), StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 20), LocalDate.of(2026, 3, 25));
        Contrat pendingOfUnknownVehicle = data.contract(
                "sweep-pending-unknown", new Immatriculation("GH-456-JK"), StatutContrat.EN_ATTENTE,
                LocalDate.of(2026, 3, 20), LocalDate.of(2026, 3, 25));
        List.of(pendingOfDamaged, otherPendingOfDamaged, runningOfDamaged, pendingOfAvailable,
                pendingOfUnknownVehicle).forEach(data.contracts::save);

        List<Contrat> cancelled = data.contractService().cancelPendingContractsOfDamagedVehicles();

        assertEquals(2, cancelled.size());
        assertTrue(cancelled.containsAll(List.of(pendingOfDamaged, otherPendingOfDamaged)));
        assertEquals(StatutContrat.ANNULE, pendingOfDamaged.getStatutContrat());
        assertEquals(StatutContrat.ANNULE, otherPendingOfDamaged.getStatutContrat());
        assertEquals(StatutContrat.EN_COURS, runningOfDamaged.getStatutContrat());
        assertEquals(StatutContrat.EN_ATTENTE, pendingOfAvailable.getStatutContrat());
        assertEquals(StatutContrat.EN_ATTENTE, pendingOfUnknownVehicle.getStatutContrat());
        assertEquals(List.of(), data.contractService().cancelPendingContractsOfDamagedVehicles());
    }

    private static final class TestData {
        private final InMemoryClientProvider clients = new InMemoryClientProvider();
        private final InMemoryVehicleProvider vehicles = new InMemoryVehicleProvider();
        private final InMemoryContractProvider contracts = new InMemoryContractProvider();
        private final InMemoryEventPublisher eventPublisher = new InMemoryEventPublisher();

        private ClientService clientService() {
            return new ClientService(clients, contracts, new ClientValidator(), CLOCK);
        }

        private VehiculeService vehicleService() {
            return new VehiculeService(vehicles, contracts, eventPublisher, new VehiculeValidator(), CLOCK);
        }

        private ContractService contractService() {
            return new ContractService(
                    contracts, clients, vehicles, new ContratValidator(new VehiculeValidator()), CLOCK);
        }

        private Client client(ClientId id, String prenom, String nom, String permis) {
            return new Client(id, prenom, nom, LocalDate.of(1990, 1, 1),
                    new NumPermis(permis), "1 rue de Paris");
        }

        private Vehicule vehicle(StatutVehicule statut) {
            return vehicle(new Immatriculation("AB-123-CD"), statut, "Modèle");
        }

        private Vehicule vehicle(Immatriculation immatriculation, StatutVehicule statut, String modele) {
            return new Vehicule(immatriculation, "Marque", modele, "Essence", "Noir",
                    LocalDate.of(2020, 1, 1), statut);
        }

        private Contrat contract(
                String key, Immatriculation immatriculation, StatutContrat statut,
                LocalDate debut, LocalDate fin) {
            return contract(key, immatriculation, statut, debut, fin, ClientId.generate());
        }

        private Contrat contract(
                String key, Immatriculation immatriculation, StatutContrat statut,
                LocalDate debut, LocalDate fin, ClientId clientId) {
            return new Contrat(ContractId.fromString(UUID.nameUUIDFromBytes(
                    key.getBytes(StandardCharsets.UTF_8)).toString()),
                    clientId, immatriculation, debut, fin, statut);
        }

        private final class InMemoryClientProvider implements ClientPersistenceProvider {
            private final Map<ClientId, Client> values = new HashMap<>();

            @Override
            public Client save(Client client) {
                values.put(client.getId(), client);
                return client;
            }

            @Override
            public Optional<Client> findById(ClientId id) {
                return Optional.ofNullable(values.get(id));
            }

            @Override
            public List<Client> findAll() {
                return new ArrayList<>(values.values());
            }

            @Override
            public Optional<Client> findByIdentity(String nom, String prenom, LocalDate dateNaissance) {
                return values.values().stream()
                        .filter(client -> client.getNom().equalsIgnoreCase(nom))
                        .filter(client -> client.getPrenom().equalsIgnoreCase(prenom))
                        .filter(client -> client.getDateNaissance().equals(dateNaissance))
                        .findFirst();
            }

            @Override
            public Optional<Client> findByNumPermis(NumPermis numPermis) {
                return values.values().stream()
                        .filter(client -> client.getNumPermis().equals(numPermis))
                        .findFirst();
            }

            @Override
            public void deleteById(ClientId id) {
                values.remove(id);
            }
        }

        private final class InMemoryVehicleProvider implements VehiculePersistenceProvider {
            private final Map<Immatriculation, Vehicule> values = new HashMap<>();
            private final List<Immatriculation> locks = new ArrayList<>();
            private final List<Integer> contractsSavedWhenLocked = new ArrayList<>();
            private int createCalls;
            private int saveCalls;

            @Override
            public void verrouillerPourReservation(Immatriculation immatriculation) {
                if (!values.containsKey(immatriculation)) {
                    throw new RessourceIntrouvableException("Véhicule introuvable : " + immatriculation);
                }
                locks.add(immatriculation);
                contractsSavedWhenLocked.add(contracts.saveCalls);
            }

            @Override
            public Vehicule create(Vehicule vehicule) {
                createCalls++;
                values.put(vehicule.getImmatriculation(), vehicule);
                return vehicule;
            }

            @Override
            public Vehicule save(Vehicule vehicule) {
                saveCalls++;
                values.put(vehicule.getImmatriculation(), vehicule);
                return vehicule;
            }

            @Override
            public Optional<Vehicule> findByImmatriculation(Immatriculation immatriculation) {
                return Optional.ofNullable(values.get(immatriculation));
            }

            @Override
            public List<Vehicule> findAll() {
                return new ArrayList<>(values.values());
            }

            @Override
            public void deleteByImmatriculation(Immatriculation immatriculation) {
                values.remove(immatriculation);
            }
        }

        private final class InMemoryEventPublisher implements VehiculeStatutEventPublisher {
            private final List<VehiculeEnPanneEvent> events = new ArrayList<>();
            private final List<StatutVehicule> statusAtPublication = new ArrayList<>();

            @Override
            public void publish(VehiculeEnPanneEvent event) {
                events.add(event);
                statusAtPublication.add(vehicles.findByImmatriculation(event.immatriculation())
                        .orElseThrow().getStatut());
            }
        }

        private final class InMemoryContractProvider implements ContratPersistenceProvider {
            private final Map<ContractId, Contrat> values = new HashMap<>();
            private int saveCalls;

            @Override
            public Contrat save(Contrat contrat) {
                saveCalls++;
                values.put(contrat.getId(), contrat);
                return contrat;
            }

            @Override
            public Optional<Contrat> findById(ContractId id) {
                return Optional.ofNullable(values.get(id));
            }

            @Override
            public List<Contrat> findAll() {
                return new ArrayList<>(values.values());
            }

            @Override
            public List<Contrat> findByVehiculeId(Immatriculation immatriculation) {
                return values.values().stream()
                        .filter(contrat -> contrat.getVehiculeId().equals(immatriculation))
                        .toList();
            }

            @Override
            public List<Contrat> findByStatut(StatutContrat statut) {
                return values.values().stream()
                        .filter(contrat -> contrat.getStatutContrat() == statut)
                        .toList();
            }

            @Override
            public void deleteById(ContractId id) {
                values.remove(id);
            }
        }
    }
}
