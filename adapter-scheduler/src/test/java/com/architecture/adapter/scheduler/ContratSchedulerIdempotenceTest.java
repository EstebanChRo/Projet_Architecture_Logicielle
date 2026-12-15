package com.architecture.adapter.scheduler;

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
import com.architecture.service.ContractService;
import com.architecture.validation.ContratValidator;
import com.architecture.validation.VehiculeValidator;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ContratSchedulerIdempotenceTest {
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-03-15T00:00:00Z"), ZoneOffset.UTC);

    @Test
    void repeatedCyclesDoNotChangeStatusesOrSaveAlreadyProcessedContracts() {
        Immatriculation immatriculation = new Immatriculation("AB-123-CD");
        ClientId clientId = ClientId.generate();
        ContratEnMemoire contrats = new ContratEnMemoire();
        Contrat contratEnCours = new Contrat(
                ContractId.generate(), clientId, immatriculation,
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 10), StatutContrat.EN_COURS);
        Contrat contratSuivant = new Contrat(
                ContractId.generate(), clientId, immatriculation,
                LocalDate.of(2026, 3, 14), LocalDate.of(2026, 3, 20), StatutContrat.EN_ATTENTE);
        contrats.seed(contratEnCours);
        contrats.seed(contratSuivant);

        ContractService contractService = new ContractService(
                contrats,
                new ClientsEnMemoire(),
                new VehiculesEnMemoire(),
                new ContratValidator(new VehiculeValidator()),
                CLOCK);
        ContratScheduler scheduler = new ContratScheduler(contractService);

        scheduler.traiterContrats();

        assertEquals(StatutContrat.EN_RETARD, contrats.findById(contratEnCours.getId())
                .orElseThrow().getStatutContrat());
        assertEquals(StatutContrat.ANNULE, contrats.findById(contratSuivant.getId())
                .orElseThrow().getStatutContrat());
        assertEquals(2, contrats.saveCalls);
        int saveCallsAfterFirstCycle = contrats.saveCalls;

        scheduler.traiterContrats();
        scheduler.traiterContrats();
        scheduler.traiterContrats();

        assertEquals(StatutContrat.EN_RETARD, contrats.findById(contratEnCours.getId())
                .orElseThrow().getStatutContrat());
        assertEquals(StatutContrat.ANNULE, contrats.findById(contratSuivant.getId())
                .orElseThrow().getStatutContrat());
        assertEquals(saveCallsAfterFirstCycle, contrats.saveCalls);
    }

    @Test
    void safetyNetCancelsPendingContractsLeftByAFailedListenerOnlyOnce() {
        Immatriculation immatriculation = new Immatriculation("AB-123-CD");
        ContratEnMemoire contrats = new ContratEnMemoire();
        VehiculesEnMemoire vehicules = new VehiculesEnMemoire();
        // État laissé par un listener en échec : véhicule EN_PANNE, contrat EN_ATTENTE non annulé.
        vehicules.save(new Vehicule(immatriculation, "Marque", "Modèle", "Essence", "Noir",
                LocalDate.of(2020, 1, 1), StatutVehicule.EN_PANNE));
        Contrat contratEnAttente = new Contrat(
                ContractId.generate(), ClientId.generate(), immatriculation,
                LocalDate.of(2026, 3, 20), LocalDate.of(2026, 3, 25), StatutContrat.EN_ATTENTE);
        contrats.seed(contratEnAttente);

        ContratScheduler scheduler = new ContratScheduler(new ContractService(
                contrats,
                new ClientsEnMemoire(),
                vehicules,
                new ContratValidator(new VehiculeValidator()),
                CLOCK));

        scheduler.traiterContrats();

        assertEquals(StatutContrat.ANNULE, contrats.findById(contratEnAttente.getId())
                .orElseThrow().getStatutContrat());
        assertEquals(1, contrats.saveCalls);

        scheduler.traiterContrats();
        scheduler.traiterContrats();

        assertEquals(1, contrats.saveCalls);
    }

    @Test
    void expiredBookingIsCancelledOnlyOnce() {
        // Client absent : réservation jamais démarrée, période entièrement passée.
        ContratEnMemoire contrats = new ContratEnMemoire();
        Contrat reservationExpiree = new Contrat(
                ContractId.generate(), ClientId.generate(), new Immatriculation("AB-123-CD"),
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 5), StatutContrat.EN_ATTENTE);
        contrats.seed(reservationExpiree);

        ContratScheduler scheduler = new ContratScheduler(new ContractService(
                contrats,
                new ClientsEnMemoire(),
                new VehiculesEnMemoire(),
                new ContratValidator(new VehiculeValidator()),
                CLOCK));

        scheduler.traiterContrats();

        assertEquals(StatutContrat.ANNULE, contrats.findById(reservationExpiree.getId())
                .orElseThrow().getStatutContrat());
        assertEquals(1, contrats.saveCalls);

        scheduler.traiterContrats();
        scheduler.traiterContrats();

        assertEquals(1, contrats.saveCalls);
    }

    private static final class ContratEnMemoire implements ContratPersistenceProvider {
        private final Map<ContractId, Contrat> valeurs = new HashMap<>();
        private int saveCalls;

        private void seed(Contrat contrat) {
            valeurs.put(contrat.getId(), contrat);
        }

        @Override
        public Contrat save(Contrat contrat) {
            saveCalls++;
            valeurs.put(contrat.getId(), contrat);
            return contrat;
        }

        @Override
        public Optional<Contrat> findById(ContractId id) {
            return Optional.ofNullable(valeurs.get(id));
        }

        @Override
        public List<Contrat> findAll() {
            return new ArrayList<>(valeurs.values());
        }

        @Override
        public List<Contrat> findByVehiculeId(Immatriculation immatriculation) {
            return valeurs.values().stream()
                    .filter(contrat -> contrat.getVehiculeId().equals(immatriculation))
                    .toList();
        }

        @Override
        public List<Contrat> findByStatut(StatutContrat statut) {
            return valeurs.values().stream()
                    .filter(contrat -> contrat.getStatutContrat() == statut)
                    .toList();
        }

        @Override
        public void deleteById(ContractId id) {
            valeurs.remove(id);
        }
    }

    private static final class ClientsEnMemoire implements ClientPersistenceProvider {
        private final Map<ClientId, Client> valeurs = new HashMap<>();

        @Override
        public Client save(Client client) {
            valeurs.put(client.getId(), client);
            return client;
        }

        @Override
        public Optional<Client> findById(ClientId id) {
            return Optional.ofNullable(valeurs.get(id));
        }

        @Override
        public List<Client> findAll() {
            return new ArrayList<>(valeurs.values());
        }

        @Override
        public Optional<Client> findByIdentity(String nom, String prenom, LocalDate dateNaissance) {
            return valeurs.values().stream()
                    .filter(client -> client.getNom().equalsIgnoreCase(nom))
                    .filter(client -> client.getPrenom().equalsIgnoreCase(prenom))
                    .filter(client -> client.getDateNaissance().equals(dateNaissance))
                    .findFirst();
        }

        @Override
        public Optional<Client> findByNumPermis(NumPermis numPermis) {
            return valeurs.values().stream()
                    .filter(client -> client.getNumPermis().equals(numPermis))
                    .findFirst();
        }

        @Override
        public void deleteById(ClientId id) {
            valeurs.remove(id);
        }
    }

    private static final class VehiculesEnMemoire implements VehiculePersistenceProvider {
        private final Map<Immatriculation, Vehicule> valeurs = new HashMap<>();

        @Override
        public void verrouillerPourReservation(Immatriculation immatriculation) {
            // Exécution sur un seul thread : aucun verrou nécessaire.
        }

        @Override
        public Vehicule create(Vehicule vehicule) {
            valeurs.put(vehicule.getImmatriculation(), vehicule);
            return vehicule;
        }

        @Override
        public Vehicule save(Vehicule vehicule) {
            valeurs.put(vehicule.getImmatriculation(), vehicule);
            return vehicule;
        }

        @Override
        public Optional<Vehicule> findByImmatriculation(Immatriculation immatriculation) {
            return Optional.ofNullable(valeurs.get(immatriculation));
        }

        @Override
        public List<Vehicule> findAll() {
            return new ArrayList<>(valeurs.values());
        }

        @Override
        public void deleteByImmatriculation(Immatriculation immatriculation) {
            valeurs.remove(immatriculation);
        }
    }
}
