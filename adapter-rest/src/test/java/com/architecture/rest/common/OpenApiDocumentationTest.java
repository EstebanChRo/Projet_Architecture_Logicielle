package com.architecture.rest.common;

import com.architecture.port.in.ClientUseCase;
import com.architecture.port.in.ContractUseCase;
import com.architecture.port.in.VehiculeUseCase;
import com.architecture.rest.RestTestApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Vérifie que la documentation OpenAPI est générée à partir des controllers et que Swagger UI est servi.
 */
@SpringBootTest(classes = RestTestApplication.class,
        properties = "springdoc.default-produces-media-type=application/json")
@AutoConfigureMockMvc
class OpenApiDocumentationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ClientUseCase clientUseCase;

    @MockitoBean
    private VehiculeUseCase vehiculeUseCase;

    @MockitoBean
    private ContractUseCase contractUseCase;

    @Test
    void servesOpenApiDescriptionOfAllEndpoints() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("API de location de véhicules"))
                .andExpect(jsonPath("$.paths['/api/v1/clients/{id}'].delete").exists())
                .andExpect(jsonPath("$.paths['/api/v1/vehicules/{immatriculation}/panne'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/contrats/{id}/demarrage'].post").exists());
    }

    @Test
    void documentsErrorResponsesAsProblemDetails() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.paths['/api/v1/contrats'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/contrats/{id}/demarrage'].post.responses['200']"
                        + ".content['application/json'].schema['$ref']")
                        .value("#/components/schemas/ContratResponse"))
                .andExpect(jsonPath("$.paths['/api/v1/contrats'].post.responses['409']['$ref']")
                        .value("#/components/responses/Conflict"))
                .andExpect(jsonPath("$.paths['/api/v1/contrats'].post.responses['400']['$ref']")
                        .value("#/components/responses/BadRequest"))
                .andExpect(jsonPath("$.paths['/api/v1/clients'].get.responses['500']['$ref']")
                        .value("#/components/responses/InternalServerError"))
                .andExpect(jsonPath("$.components.schemas.ProblemDetail.properties.code").exists());
    }

    @Test
    void servesSwaggerUi() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Swagger UI")));
    }
}
