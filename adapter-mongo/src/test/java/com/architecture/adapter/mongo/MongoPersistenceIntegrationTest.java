package com.architecture.adapter.mongo;

import com.architecture.adapter.mongo.providers.ClientMongoPersistenceProvider;
import com.architecture.adapter.mongo.providers.VehiculeMongoPersistenceProvider;
import com.architecture.adapter.mongo.repositories.ClientMongoRepository;
import com.architecture.adapter.mongo.repositories.VehiculeMongoRepository;
import com.architecture.exception.ClientDejaExistantException;
import com.architecture.exception.PermisDejaUtiliseException;
import com.architecture.exception.RessourceIntrouvableException;
import com.architecture.exception.VehiculeDejaExistantException;
import com.architecture.model.Client;
import com.architecture.model.ClientId;
import com.architecture.model.Immatriculation;
import com.architecture.model.NumPermis;
import com.architecture.model.StatutVehicule;
import com.architecture.model.Vehicule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.bson.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.mongo.DataMongoTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.utility.DockerImageName;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DataMongoTest(properties = "spring.data.mongodb.auto-index-creation=true")
@Import({ClientMongoPersistenceProvider.class, VehiculeMongoPersistenceProvider.class})
@Testcontainers(disabledWithoutDocker = true)
class MongoPersistenceIntegrationTest {
    private static final LocalDate DATE_NAISSANCE = LocalDate.of(1990, 2, 3);

    @Container
    private static final MongoDBContainer MONGO = new MongoDBContainer(
            DockerImageName.parse("mongo:7.0"));

    @Autowired
    private ClientMongoRepository clientRepository;

    @Autowired
    private VehiculeMongoRepository vehiculeRepository;

    @Autowired
    private ClientMongoPersistenceProvider clientProvider;

    @Autowired
    private VehiculeMongoPersistenceProvider vehiculeProvider;

    @Autowired
    private MongoTemplate mongoTemplate;

    @DynamicPropertySource
    static void configureMongo(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", MONGO::getReplicaSetUrl);
    }

    @BeforeEach
    void clearCollections() {
        clientRepository.deleteAll();
        vehiculeRepository.deleteAll();
    }

    @Test
    void identityLookupAndInsertionIgnoreCaseButDistinguishAccents() {
        Client existing = client("Alice", "Martin", "AB123");
        clientProvider.save(existing);

        assertEquals(existing.getId(), clientProvider.findByIdentity(
                "MARTIN", "alice", DATE_NAISSANCE).orElseThrow().getId());
        assertThrows(ClientDejaExistantException.class,
                () -> clientProvider.save(client("alice", "MARTIN", "CD456")));

        Client accented = client("Alice", "Martín", "EF789");
        clientProvider.save(accented);
        assertEquals(accented.getId(), clientProvider.findByIdentity(
                "Martín", "Alice", DATE_NAISSANCE).orElseThrow().getId());
    }

    @Test
    void duplicatePermitIsTranslatedToDomainException() {
        clientProvider.save(client("Alice", "Martin", "AB123"));

        assertThrows(PermisDejaUtiliseException.class,
                () -> clientProvider.save(client("Bob", "Durand", "AB123")));
    }

    @Test
    void duplicateVehicleCreationFailsButExistingVehicleCanBeUpdated() {
        Vehicule vehicle = vehicle("AB-123-CD", "Clio");
        vehiculeProvider.create(vehicle);

        assertThrows(VehiculeDejaExistantException.class,
                () -> vehiculeProvider.create(vehicle("AB-123-CD", "Mégane")));

        Vehicule update = vehicle("AB-123-CD", "Mégane");
        vehiculeProvider.save(update);
        assertEquals("Mégane", vehiculeProvider.findByImmatriculation(
                update.getImmatriculation()).orElseThrow().getModele());
    }

    @Test
    void lockingVehicleForBookingWritesItsDocumentAndRejectsUnknownVehicle() {
        Vehicule vehicle = vehicle("AB-123-CD", "Clio");
        vehiculeProvider.create(vehicle);

        vehiculeProvider.verrouillerPourReservation(vehicle.getImmatriculation());
        vehiculeProvider.verrouillerPourReservation(vehicle.getImmatriculation());

        Document document = mongoTemplate.getCollection("vehicules").find(new Document("_id", "AB-123-CD")).first();
        assertEquals(2, document.getInteger("verrouReservation"));
        assertEquals("Clio", vehiculeProvider.findByImmatriculation(
                vehicle.getImmatriculation()).orElseThrow().getModele());
        assertThrows(RessourceIntrouvableException.class,
                () -> vehiculeProvider.verrouillerPourReservation(new Immatriculation("ZZ-999-ZZ")));
    }

    @Test
    void existingClientCanBeUpdatedWithoutDuplicateIdentityError() {
        Client existing = client("Alice", "Martin", "AB123");
        clientProvider.save(existing);

        Client update = new Client(
                existing.getId(), "Alice", "Martin", DATE_NAISSANCE,
                new NumPermis("AB123"), "2 rue de Paris");
        clientProvider.save(update);

        assertEquals("2 rue de Paris", clientProvider.findById(existing.getId()).orElseThrow().getAdresse());
    }

    private static Client client(String prenom, String nom, String permis) {
        return new Client(
                ClientId.generate(), prenom, nom, DATE_NAISSANCE,
                new NumPermis(permis), "1 rue de Paris");
    }

    private static Vehicule vehicle(String immatriculation, String modele) {
        return new Vehicule(
                new Immatriculation(immatriculation), "Renault", modele, "Essence", "Noir",
                LocalDate.of(2020, 5, 6), StatutVehicule.DISPONIBLE);
    }
}
