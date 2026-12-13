package com.architecture.adapter.mongo.mapper;

import com.architecture.adapter.mongo.entities.ClientEntity;
import com.architecture.adapter.mongo.entities.ContratEntity;
import com.architecture.adapter.mongo.entities.VehiculeEntity;
import com.architecture.model.Client;
import com.architecture.model.ClientId;
import com.architecture.model.ContractId;
import com.architecture.model.Contrat;
import com.architecture.model.Immatriculation;
import com.architecture.model.NumPermis;
import com.architecture.model.StatutContrat;
import com.architecture.model.StatutVehicule;
import com.architecture.model.Vehicule;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EntityMapperTest {
    @Test
    void clientMapperPreservesIdFieldsAndIsoDate() {
        Client client = new Client(
                new ClientId(UUID.fromString("6d71c1a8-cd8f-4f4d-8cb6-9101c59760f0")),
                "Alice",
                "Martin",
                LocalDate.of(1990, 2, 3),
                new NumPermis("ab123"),
                "1 rue de Paris");

        ClientEntity entity = ClientEntityMapper.toDocument(client);
        assertEquals("6d71c1a8-cd8f-4f4d-8cb6-9101c59760f0", entity.getId());
        assertEquals("1990-02-03", entity.getDateNaissance());

        Client restored = ClientEntityMapper.toDomain(entity);
        assertEquals(client.getId(), restored.getId());
        assertEquals(client.getPrenom(), restored.getPrenom());
        assertEquals(client.getNom(), restored.getNom());
        assertEquals(client.getDateNaissance(), restored.getDateNaissance());
        assertEquals(client.getNumPermis(), restored.getNumPermis());
        assertEquals(client.getAdresse(), restored.getAdresse());
    }

    @Test
    void vehicleMapperPreservesRegistrationDateAndEnumName() {
        Vehicule vehicule = new Vehicule(
                new Immatriculation("ab-123-cd"),
                "Renault",
                "Clio",
                "Essence",
                "Noir",
                LocalDate.of(2020, 5, 6),
                StatutVehicule.EN_PANNE);

        VehiculeEntity entity = VehiculeEntityMapper.toDocument(vehicule);
        assertEquals("AB-123-CD", entity.getImmatriculation());
        assertEquals("2020-05-06", entity.getDateAcquisition());
        assertEquals("EN_PANNE", entity.getStatut());

        Vehicule restored = VehiculeEntityMapper.toDomain(entity);
        assertEquals(vehicule.getImmatriculation(), restored.getImmatriculation());
        assertEquals(vehicule.getdateAcquisition(), restored.getdateAcquisition());
        assertEquals(vehicule.getStatut(), restored.getStatut());
    }

    @Test
    void contractMapperPreservesIdsReferencesDatesAndEnumName() {
        Contrat contrat = new Contrat(
                new ContractId(UUID.fromString("7b6fc28d-ea06-4fc6-907d-b91960736210")),
                new ClientId(UUID.fromString("6d71c1a8-cd8f-4f4d-8cb6-9101c59760f0")),
                new Immatriculation("AB-123-CD"),
                LocalDate.of(2026, 8, 10),
                LocalDate.of(2026, 8, 15),
                StatutContrat.EN_RETARD);

        ContratEntity entity = ContratEntityMapper.toDocument(contrat);
        assertEquals("7b6fc28d-ea06-4fc6-907d-b91960736210", entity.getId());
        assertEquals("6d71c1a8-cd8f-4f4d-8cb6-9101c59760f0", entity.getClientId());
        assertEquals("AB-123-CD", entity.getVehiculeId());
        assertEquals("2026-08-10", entity.getDateDebut());
        assertEquals("2026-08-15", entity.getDateFin());
        assertEquals("EN_RETARD", entity.getStatut());

        Contrat restored = ContratEntityMapper.toDomain(entity);
        assertEquals(contrat.getId(), restored.getId());
        assertEquals(contrat.getClientId(), restored.getClientId());
        assertEquals(contrat.getVehiculeId(), restored.getVehiculeId());
        assertEquals(contrat.getDateDebut(), restored.getDateDebut());
        assertEquals(contrat.getDateFin(), restored.getDateFin());
        assertEquals(contrat.getStatutContrat(), restored.getStatutContrat());
    }
}
