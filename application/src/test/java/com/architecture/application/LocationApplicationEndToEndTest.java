package com.architecture.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.time.LocalDate;
import java.time.ZoneId;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Test de bout en bout : API REST → domaine → MongoDB réel (Testcontainers) → événement de panne →
 * listener → annulation du contrat en attente. Ignoré si Docker n'est pas disponible.
 */
@SpringBootTest(properties = "scheduler.actif=false")
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class LocationApplicationEndToEndTest {

    @Container
    @ServiceConnection
    static final MongoDBContainer MONGO = new MongoDBContainer(DockerImageName.parse("mongo:7.0"));

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void declaringVehicleDamagedCancelsPendingContractInDatabase() throws Exception {
        LocalDate demain = LocalDate.now(ZoneId.of("Europe/Paris")).plusDays(1);

        String clientId = postAndReadId("/api/v1/clients", """
                {"nom": "Dupont", "prenom": "Jeanne", "dateNaissance": "1990-04-12",
                 "numPermis": "PERMIS-E2E-001", "adresse": "1 rue de Paris"}""");
        mockMvc.perform(post("/api/v1/vehicules").contentType(MediaType.APPLICATION_JSON).content("""
                        {"immatriculation": "EE-123-EE", "marque": "Peugeot", "modele": "208",
                         "motorisation": "Essence", "couleur": "Bleu", "dateAcquisition": "2024-01-10"}"""))
                .andExpect(status().isCreated());
        String contratId = postAndReadId("/api/v1/contrats", """
                {"clientId": "%s", "immatriculation": "EE-123-EE",
                 "dateDebut": "%s", "dateFin": "%s"}""".formatted(clientId, demain, demain.plusDays(2)));

        mockMvc.perform(post("/api/v1/vehicules/EE-123-EE/panne"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("EN_PANNE"));

        mockMvc.perform(get("/api/v1/contrats/{id}", contratId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ANNULE"));
    }

    private String postAndReadId(String uri, String body) throws Exception {
        String response = mockMvc.perform(post(uri).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(response);
        return json.get("id").asText();
    }
}
