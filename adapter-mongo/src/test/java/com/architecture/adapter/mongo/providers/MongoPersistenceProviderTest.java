package com.architecture.adapter.mongo.providers;

import com.architecture.adapter.mongo.entities.ClientEntity;
import com.architecture.adapter.mongo.entities.ContratEntity;
import com.architecture.adapter.mongo.entities.VehiculeEntity;
import com.architecture.adapter.mongo.repositories.ClientMongoRepository;
import com.architecture.adapter.mongo.repositories.ContratMongoRepository;
import com.architecture.adapter.mongo.repositories.VehiculeMongoRepository;
import com.architecture.model.Client;
import com.architecture.model.ClientId;
import com.architecture.model.ContractId;
import com.architecture.model.Contrat;
import com.architecture.model.Immatriculation;
import com.architecture.model.NumPermis;
import com.architecture.model.StatutContrat;
import com.architecture.model.StatutVehicule;
import com.architecture.model.Vehicule;
import com.architecture.exception.VehiculeDejaExistantException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoOperations;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MongoPersistenceProviderTest {
    private static final String CLIENT_ID = "6d71c1a8-cd8f-4f4d-8cb6-9101c59760f0";
    private static final String CONTRAT_ID = "7b6fc28d-ea06-4fc6-907d-b91960736210";
    private static final String IMMATRICULATION = "AB-123-CD";

    @Test
    void clientProviderMapsAndDelegatesPersistenceOperations() {
        ClientMongoRepository repository = mock(ClientMongoRepository.class);
        ClientMongoPersistenceProvider provider = new ClientMongoPersistenceProvider(repository);
        ClientEntity entity = new ClientEntity(
                CLIENT_ID, "Alice", "Martin", "1990-02-03", "AB123", "1 rue de Paris");
        Client client = client(entity);

        when(repository.save(any(ClientEntity.class))).thenReturn(entity);
        when(repository.findById(CLIENT_ID)).thenReturn(Optional.of(entity));
        when(repository.findByNomAndPrenomAndDateNaissance("Martin", "Alice", "1990-02-03"))
                .thenReturn(Optional.of(entity));
        when(repository.findByNumPermis("AB123")).thenReturn(Optional.of(entity));
        when(repository.findAll()).thenReturn(List.of(entity));

        assertEquals(client.getId(), provider.save(client).getId());
        assertEquals(client.getId(), provider.findById(client.getId()).orElseThrow().getId());
        assertEquals(client.getId(), provider.findByIdentity(
                "Martin", "Alice", LocalDate.of(1990, 2, 3)).orElseThrow().getId());
        assertEquals(client.getId(), provider.findByNumPermis(client.getNumPermis()).orElseThrow().getId());
        assertEquals(List.of(client.getId()), provider.findAll().stream().map(Client::getId).toList());

        provider.deleteById(client.getId());

        verify(repository).save(any(ClientEntity.class));
        verify(repository).findById(CLIENT_ID);
        verify(repository).findByNomAndPrenomAndDateNaissance("Martin", "Alice", "1990-02-03");
        verify(repository).findByNumPermis("AB123");
        verify(repository).deleteById(CLIENT_ID);
    }

    @Test
    void vehiculeProviderMapsAndDelegatesPersistenceOperations() {
        VehiculeMongoRepository repository = mock(VehiculeMongoRepository.class);
        VehiculeMongoPersistenceProvider provider = new VehiculeMongoPersistenceProvider(repository, mock(MongoOperations.class));
        VehiculeEntity entity = new VehiculeEntity(
                IMMATRICULATION, "Renault", "Clio", "Essence", "Noir", "2020-05-06", "DISPONIBLE");
        Vehicule vehicule = vehicule(entity);

        when(repository.save(any(VehiculeEntity.class))).thenReturn(entity);
        when(repository.findById(IMMATRICULATION)).thenReturn(Optional.of(entity));
        when(repository.findAll()).thenReturn(List.of(entity));

        assertEquals(vehicule.getImmatriculation(), provider.save(vehicule).getImmatriculation());
        assertEquals(vehicule.getImmatriculation(), provider.findByImmatriculation(
                vehicule.getImmatriculation()).orElseThrow().getImmatriculation());
        assertEquals(List.of(vehicule.getImmatriculation()),
                provider.findAll().stream().map(Vehicule::getImmatriculation).toList());

        provider.deleteByImmatriculation(vehicule.getImmatriculation());

        verify(repository).save(any(VehiculeEntity.class));
        verify(repository).findById(IMMATRICULATION);
        verify(repository).deleteById(IMMATRICULATION);
    }

    @Test
    void vehiculeProviderUsesInsertForCreateAndSaveForUpdates() {
        VehiculeMongoRepository repository = mock(VehiculeMongoRepository.class);
        VehiculeMongoPersistenceProvider provider = new VehiculeMongoPersistenceProvider(repository, mock(MongoOperations.class));
        VehiculeEntity entity = new VehiculeEntity(
                IMMATRICULATION, "Renault", "Clio", "Essence", "Noir", "2020-05-06", "DISPONIBLE");
        Vehicule vehicule = vehicule(entity);

        when(repository.insert(any(VehiculeEntity.class))).thenReturn(entity);
        when(repository.save(any(VehiculeEntity.class))).thenReturn(entity);

        provider.create(vehicule);
        provider.save(vehicule);

        verify(repository).insert(any(VehiculeEntity.class));
        verify(repository).save(any(VehiculeEntity.class));
    }

    @Test
    void vehiculeProviderTranslatesDuplicateCreate() {
        VehiculeMongoRepository repository = mock(VehiculeMongoRepository.class);
        VehiculeMongoPersistenceProvider provider = new VehiculeMongoPersistenceProvider(repository, mock(MongoOperations.class));
        Vehicule vehicule = vehicule(new VehiculeEntity(
                IMMATRICULATION, "Renault", "Clio", "Essence", "Noir", "2020-05-06", "DISPONIBLE"));
        when(repository.insert(any(VehiculeEntity.class)))
                .thenThrow(new DuplicateKeyException("duplicate key error index: _id_"));

        assertThrows(VehiculeDejaExistantException.class, () -> provider.create(vehicule));
    }

    @Test
    void contratProviderMapsAndDelegatesPersistenceOperations() {
        ContratMongoRepository repository = mock(ContratMongoRepository.class);
        ContratMongoPersistenceProvider provider = new ContratMongoPersistenceProvider(repository);
        ContratEntity entity = new ContratEntity(
                CONTRAT_ID, CLIENT_ID, IMMATRICULATION, "2026-08-10", "2026-08-15", "EN_RETARD");
        Contrat contrat = contrat(entity);

        when(repository.save(any(ContratEntity.class))).thenReturn(entity);
        when(repository.findById(CONTRAT_ID)).thenReturn(Optional.of(entity));
        when(repository.findByVehiculeId(IMMATRICULATION)).thenReturn(List.of(entity));
        when(repository.findByStatut("EN_RETARD")).thenReturn(List.of(entity));
        when(repository.findAll()).thenReturn(List.of(entity));

        assertEquals(contrat.getId(), provider.save(contrat).getId());
        assertEquals(contrat.getId(), provider.findById(contrat.getId()).orElseThrow().getId());
        assertEquals(List.of(contrat.getId()), provider.findByVehiculeId(
                contrat.getVehiculeId()).stream().map(Contrat::getId).toList());
        assertEquals(List.of(contrat.getId()), provider.findByStatut(
                StatutContrat.EN_RETARD).stream().map(Contrat::getId).toList());
        assertEquals(List.of(contrat.getId()), provider.findAll().stream().map(Contrat::getId).toList());

        provider.deleteById(contrat.getId());

        verify(repository).save(any(ContratEntity.class));
        verify(repository).findById(CONTRAT_ID);
        verify(repository).findByVehiculeId(IMMATRICULATION);
        verify(repository).findByStatut("EN_RETARD");
        verify(repository).deleteById(CONTRAT_ID);
    }

    private static Client client(ClientEntity entity) {
        return new Client(
                ClientId.fromString(entity.getId()),
                entity.getPrenom(),
                entity.getNom(),
                LocalDate.parse(entity.getDateNaissance()),
                new NumPermis(entity.getNumPermis()),
                entity.getAdresse());
    }

    private static Vehicule vehicule(VehiculeEntity entity) {
        return new Vehicule(
                new Immatriculation(entity.getImmatriculation()),
                entity.getMarque(),
                entity.getModele(),
                entity.getMotorisation(),
                entity.getCouleur(),
                LocalDate.parse(entity.getDateAcquisition()),
                StatutVehicule.valueOf(entity.getStatut()));
    }

    private static Contrat contrat(ContratEntity entity) {
        return new Contrat(
                ContractId.fromString(entity.getId()),
                ClientId.fromString(entity.getClientId()),
                new Immatriculation(entity.getVehiculeId()),
                LocalDate.parse(entity.getDateDebut()),
                LocalDate.parse(entity.getDateFin()),
                StatutContrat.valueOf(entity.getStatut()));
    }
}
