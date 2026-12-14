package com.architecture.service;

import com.architecture.exception.ChevauchementLocationException;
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
import com.architecture.validation.ContratValidator;
import com.architecture.validation.VehiculeValidator;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Deux réservations simultanées du même véhicule sur la même période :
 * une seule doit être acceptée, l'autre doit être refusée pour chevauchement.
 */
class ContractServiceConcurrenceTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-03-15T10:00:00Z"), ZoneOffset.UTC);
    private static final Immatriculation VEHICULE = new Immatriculation("AB-123-CD");

    @Test
    void deuxReservationsSimultaneesDuMemeVehiculeNeSontPasAccepteesToutesLesDeux() throws Exception {
        ContratsLents contrats = new ContratsLents();
        ClientId clientA = ClientId.generate();
        ClientId clientB = ClientId.generate();
        ContractService service = new ContractService(
                contrats,
                new Clients(clientA, clientB),
                new Vehicules(),
                new ContratValidator(new VehiculeValidator()),
                CLOCK);

        List<Object> resultats = reserverEnMemeTemps(service, clientA, clientB);

        long acceptees = resultats.stream().filter(Contrat.class::isInstance).count();
        long refusees = resultats.stream().filter(ChevauchementLocationException.class::isInstance).count();
        assertEquals(1, acceptees, "résultats : " + resultats);
        assertEquals(1, refusees, "résultats : " + resultats);
        assertEquals(1, contrats.findByVehiculeId(VEHICULE).size());
    }

    private static List<Object> reserverEnMemeTemps(ContractService service, ClientId... clients)
            throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(clients.length);
        CountDownLatch depart = new CountDownLatch(1);
        try {
            List<Future<Object>> futures = new ArrayList<>();
            for (ClientId client : clients) {
                futures.add(executor.submit(() -> {
                    depart.await();
                    try {
                        return service.create(new Contrat(ContractId.generate(), client, VEHICULE,
                                LocalDate.of(2026, 3, 20), LocalDate.of(2026, 3, 25), null));
                    } catch (RuntimeException e) {
                        return e;
                    }
                }));
            }
            depart.countDown();
            List<Object> resultats = new ArrayList<>();
            for (Future<Object> future : futures) {
                resultats.add(future.get(10, TimeUnit.SECONDS));
            }
            return resultats;
        } finally {
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS));
        }
    }

    /**
     * Persistance en mémoire dont la lecture des contrats d'un véhicule est volontairement lente,
     * pour que les deux réservations se croisent entre la vérification et l'enregistrement.
     */
    private static final class ContratsLents implements ContratPersistenceProvider {
        private final Map<ContractId, Contrat> valeurs = new ConcurrentHashMap<>();

        @Override
        public Contrat save(Contrat contrat) {
            valeurs.put(contrat.getId(), contrat);
            return contrat;
        }

        @Override
        public Optional<Contrat> findById(ContractId id) {
            return Optional.ofNullable(valeurs.get(id));
        }

        @Override
        public List<Contrat> findAll() {
            return List.copyOf(valeurs.values());
        }

        @Override
        public List<Contrat> findByVehiculeId(Immatriculation immatriculation) {
            List<Contrat> resultat = valeurs.values().stream()
                    .filter(contrat -> contrat.getVehiculeId().equals(immatriculation))
                    .toList();
            try {
                Thread.sleep(200);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return resultat;
        }

        @Override
        public List<Contrat> findByStatut(StatutContrat statut) {
            return valeurs.values().stream().filter(contrat -> contrat.getStatutContrat() == statut).toList();
        }

        @Override
        public void deleteById(ContractId id) {
            valeurs.remove(id);
        }
    }

    private static final class Clients implements ClientPersistenceProvider {
        private final Map<ClientId, Client> valeurs = new ConcurrentHashMap<>();

        private Clients(ClientId... ids) {
            int numero = 0;
            for (ClientId id : ids) {
                numero++;
                valeurs.put(id, new Client(id, "Prenom", "Nom" + numero, LocalDate.of(1990, 1, 1),
                        new NumPermis("PERMIS" + numero), "1 rue de Paris"));
            }
        }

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
            return List.copyOf(valeurs.values());
        }

        @Override
        public Optional<Client> findByIdentity(String nom, String prenom, LocalDate dateNaissance) {
            return Optional.empty();
        }

        @Override
        public Optional<Client> findByNumPermis(NumPermis numPermis) {
            return Optional.empty();
        }

        @Override
        public void deleteById(ClientId id) {
            valeurs.remove(id);
        }
    }

    private static final class Vehicules implements VehiculePersistenceProvider {
        private final Vehicule vehicule = new Vehicule(VEHICULE, "Peugeot", "208", "Essence", "Bleu",
                LocalDate.of(2024, 1, 10), StatutVehicule.DISPONIBLE);

        @Override
        public Vehicule create(Vehicule v) {
            return v;
        }

        @Override
        public Vehicule save(Vehicule v) {
            return v;
        }

        @Override
        public Optional<Vehicule> findByImmatriculation(Immatriculation immatriculation) {
            return VEHICULE.equals(immatriculation) ? Optional.of(vehicule) : Optional.empty();
        }

        @Override
        public List<Vehicule> findAll() {
            return List.of(vehicule);
        }

        @Override
        public void deleteByImmatriculation(Immatriculation immatriculation) {
        }
    }
}
