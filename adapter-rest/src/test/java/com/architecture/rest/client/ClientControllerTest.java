package com.architecture.rest.client;

import com.architecture.exception.ClientDejaExistantException;
import com.architecture.exception.RessourceIntrouvableException;
import com.architecture.model.Client;
import com.architecture.model.ClientId;
import com.architecture.model.NumPermis;
import com.architecture.port.in.ClientUseCase;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ClientController.class)
class ClientControllerTest {

    private static final String BODY = """
            {"nom": "Dupont", "prenom": "Jean", "dateNaissance": "1990-05-12",
             "numPermis": "ab123", "adresse": "1 rue de la Paix, Paris"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ClientUseCase clientUseCase;

    private static Client client(ClientId id) {
        return new Client(id, "Jean", "Dupont", LocalDate.of(1990, 5, 12), new NumPermis("ab123"), "1 rue de la Paix, Paris");
    }

    @Test
    void getAll_retourneLesClients() throws Exception {
        when(clientUseCase.readAll()).thenReturn(List.of(client(ClientId.generate()), client(ClientId.generate())));

        mockMvc.perform(get("/api/v1/clients"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].nom").value("Dupont"));
    }

    @Test
    void getOne_retourneLeClient() throws Exception {
        ClientId id = ClientId.generate();
        when(clientUseCase.read(id)).thenReturn(client(id));

        mockMvc.perform(get("/api/v1/clients/{id}", id.valeur()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.numPermis").value("AB123"))
                .andExpect(jsonPath("$.dateNaissance").value("1990-05-12"));
    }

    @Test
    void getOne_clientInconnu_404() throws Exception {
        ClientId id = ClientId.generate();
        when(clientUseCase.read(id)).thenThrow(new RessourceIntrouvableException("Client introuvable"));

        mockMvc.perform(get("/api/v1/clients/{id}", id.valeur()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Client introuvable"))
                .andExpect(jsonPath("$.code").value("RessourceIntrouvableException"));
    }

    @Test
    void getOne_identifiantMalForme_400() throws Exception {
        mockMvc.perform(get("/api/v1/clients/{id}", "pas-un-uuid"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(clientUseCase);
    }

    @Test
    void create_201AvecLocation() throws Exception {
        when(clientUseCase.create(any())).thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(post("/api/v1/clients").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/clients/" + capturedId())))
                .andExpect(jsonPath("$.nom").value("Dupont"))
                .andExpect(jsonPath("$.numPermis").value("AB123"));
    }

    private String capturedId() {
        ArgumentCaptor<Client> captor = ArgumentCaptor.forClass(Client.class);
        verify(clientUseCase).create(captor.capture());
        return captor.getValue().getId().toString();
    }

    @Test
    void create_champsInvalides_400AvecDetailParChamp() throws Exception {
        String invalide = """
                {"nom": "", "prenom": "Jean", "numPermis": "ab123", "adresse": "Paris"}
                """;

        mockMvc.perform(post("/api/v1/clients").contentType(MediaType.APPLICATION_JSON).content(invalide))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ValidationEchouee"))
                .andExpect(jsonPath("$.erreurs.nom").exists())
                .andExpect(jsonPath("$.erreurs.dateNaissance").exists());
        verifyNoInteractions(clientUseCase);
    }

    @Test
    void create_jsonIllisible_400() throws Exception {
        mockMvc.perform(post("/api/v1/clients").contentType(MediaType.APPLICATION_JSON).content("{\"dateNaissance\": \"pas une date\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void create_clientDejaExistant_409() throws Exception {
        when(clientUseCase.create(any())).thenThrow(new ClientDejaExistantException("Client déjà existant"));

        mockMvc.perform(post("/api/v1/clients").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ClientDejaExistantException"));
    }

    @Test
    void update_utiliseLIdentifiantDeLUri() throws Exception {
        ClientId id = ClientId.generate();
        when(clientUseCase.update(any())).thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(put("/api/v1/clients/{id}", id.valeur()).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()));

        ArgumentCaptor<Client> captor = ArgumentCaptor.forClass(Client.class);
        verify(clientUseCase).update(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo(id);
    }

    @Test
    void delete_204() throws Exception {
        ClientId id = ClientId.generate();

        mockMvc.perform(delete("/api/v1/clients/{id}", id.valeur()))
                .andExpect(status().isNoContent());
        verify(clientUseCase).delete(id);
    }

    @Test
    void illegalArgumentHorsDomaine_500SansFuiteDeDetail() throws Exception {
        when(clientUseCase.readAll()).thenThrow(new IllegalArgumentException("Invalid BSON field name $x"));

        mockMvc.perform(get("/api/v1/clients"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("ErreurInterne"))
                .andExpect(jsonPath("$.detail").value("Une erreur interne est survenue."));
    }

    @Test
    void erreurInattendue_500SansFuiteDeDetail() throws Exception {
        doThrow(new IllegalStateException("détail technique interne")).when(clientUseCase).readAll();

        mockMvc.perform(get("/api/v1/clients"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value("Une erreur interne est survenue."));
    }
}
