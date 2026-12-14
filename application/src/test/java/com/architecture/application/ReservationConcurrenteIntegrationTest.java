package com.architecture.application;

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
import com.architecture.port.in.ClientUseCase;
import com.architecture.port.in.ContractUseCase;
import com.architecture.port.in.VehiculeUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Réservations simultanées du même véhicule sur la même période, contre un vrai MongoDB en replica set
 * (Testcontainers) : une seule doit aboutir, les autres sont refusées pour chevauchement.
 * Ignoré si Docker n'est pas disponible.
 */
@SpringBootTest(properties = "scheduler.actif=false")
@Testcontainers(disabledWithoutDocker = true)
class ReservationConcurrenteIntegrationTest {
    private static final int RESERVATIONS_SIMULTANEES = 6;

    @Container
    @ServiceConnection
    static final MongoDBContainer MONGO = new MongoDBContainer(DockerImageName.parse("mongo:7.0"));

    @Autowired
    private ClientUseCase clientUseCase;

    @Autowired
    private VehiculeUseCase vehiculeUseCase;

    @Autowired
    private ContractUseCase contractUseCase;

    @Test
    void onlyOneOfSimultaneousOverlappingBookingsSucceeds() throws Exception {
        LocalDate demain = LocalDate.now(ZoneId.of("Europe/Paris")).plusDays(1);
        Client client = clientUseCase.create(new Client(ClientId.generate(), "Jeanne", "Concurrence",
                LocalDate.of(1990, 4, 12), new NumPermis("PERMIS-CONC-001"), "1 rue de Paris"));
        Immatriculation immatriculation = new Immatriculation("CC-123-CC");
        vehiculeUseCase.create(new Vehicule(immatriculation, "Peugeot", "208", "Essence", "Bleu",
                LocalDate.of(2024, 1, 10), StatutVehicule.DISPONIBLE));

        CountDownLatch depart = new CountDownLatch(1);
        ExecutorService threads = Executors.newFixedThreadPool(RESERVATIONS_SIMULTANEES);
        List<Future<Contrat>> reservations = new ArrayList<>();
        try {
            for (int i = 0; i < RESERVATIONS_SIMULTANEES; i++) {
                reservations.add(threads.submit(() -> {
                    depart.await();
                    return contractUseCase.create(new Contrat(ContractId.generate(), client.getId(),
                            immatriculation, demain, demain.plusDays(2), StatutContrat.EN_ATTENTE));
                }));
            }
            depart.countDown();

            int acceptees = 0;
            int refusees = 0;
            for (Future<Contrat> reservation : reservations) {
                try {
                    reservation.get(60, TimeUnit.SECONDS);
                    acceptees++;
                } catch (java.util.concurrent.ExecutionException echec) {
                    assertThat(echec.getCause()).isInstanceOf(ChevauchementLocationException.class);
                    refusees++;
                }
            }

            assertThat(acceptees).isEqualTo(1);
            assertThat(refusees).isEqualTo(RESERVATIONS_SIMULTANEES - 1);
            assertThat(contractUseCase.readAll())
                    .filteredOn(contrat -> contrat.getVehiculeId().equals(immatriculation))
                    .hasSize(1);
        } finally {
            threads.shutdownNow();
        }
    }
}
