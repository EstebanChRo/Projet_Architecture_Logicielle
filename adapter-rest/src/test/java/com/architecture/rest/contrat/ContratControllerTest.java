package com.architecture.rest.contrat;

import com.architecture.exception.ChevauchementLocationException;
import com.architecture.exception.ContratNonModifiableException;
import com.architecture.exception.VehiculeEnPanneException;
import com.architecture.model.ClientId;
import com.architecture.model.ContractId;
import com.architecture.model.Contrat;
import com.architecture.model.Immatriculation;
import com.architecture.model.StatutContrat;
import com.architecture.port.in.ContractUseCase;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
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

@WebMvcTest(ContratController.class)
class ContratControllerTest {

    private static final UUID CLIENT = UUID.randomUUID();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ContractUseCase contractUseCase;

    private static Contrat contrat(ContractId id, StatutContrat statut) {
        return new Contrat(id, new ClientId(CLIENT), new Immatriculation("AB-123-CD"),
                LocalDate.of(2027, 1, 10), LocalDate.of(2027, 1, 20), statut);
    }

    private static String body(String dateDebut, String dateFin) {
        return """
                {"clientId": "%s", "immatriculation": "AB-123-CD", "dateDebut": "%s", "dateFin": "%s"}
                """.formatted(CLIENT, dateDebut, dateFin);
    }

    @Test
    void getAll_retourneLesContrats() throws Exception {
        when(contractUseCase.readAll()).thenReturn(List.of(contrat(ContractId.generate(), StatutContrat.EN_COURS)));

        mockMvc.perform(get("/api/v1/contrats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].clientId").value(CLIENT.toString()))
                .andExpect(jsonPath("$[0].immatriculation").value("AB-123-CD"))
                .andExpect(jsonPath("$[0].statut").value("EN_COURS"));
    }

    @Test
    void create_reservationEnAttente_201() throws Exception {
        when(contractUseCase.create(any())).thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(post("/api/v1/contrats").contentType(MediaType.APPLICATION_JSON).content(body("2027-01-10", "2027-01-20")))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE"))
                .andExpect(jsonPath("$.dateFin").value("2027-01-20"));
    }

    @Test
    void create_periodeIncoherente_400() throws Exception {
        mockMvc.perform(post("/api/v1/contrats").contentType(MediaType.APPLICATION_JSON).content(body("2027-01-20", "2027-01-10")))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(contractUseCase);
    }

    @Test
    void create_champManquant_400() throws Exception {
        mockMvc.perform(post("/api/v1/contrats").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"immatriculation\": \"AB-123-CD\", \"dateDebut\": \"2027-01-10\", \"dateFin\": \"2027-01-20\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs.clientId").exists());
    }

    @Test
    void create_chevauchement_409() throws Exception {
        when(contractUseCase.create(any())).thenThrow(new ChevauchementLocationException("Véhicule déjà loué"));

        mockMvc.perform(post("/api/v1/contrats").contentType(MediaType.APPLICATION_JSON).content(body("2027-01-10", "2027-01-20")))
                .andExpect(status().isConflict());
    }

    @Test
    void create_vehiculeEnPanne_422() throws Exception {
        when(contractUseCase.create(any())).thenThrow(new VehiculeEnPanneException("Véhicule en panne"));

        mockMvc.perform(post("/api/v1/contrats").contentType(MediaType.APPLICATION_JSON).content(body("2027-01-10", "2027-01-20")))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void update_delegueAuPortInAvecLIdentifiantDeLUri() throws Exception {
        ContractId id = ContractId.generate();
        when(contractUseCase.update(any())).thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(put("/api/v1/contrats/{id}", id.valeur()).contentType(MediaType.APPLICATION_JSON).content(body("2027-02-01", "2027-02-05")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.dateDebut").value("2027-02-01"));

        ArgumentCaptor<Contrat> captor = ArgumentCaptor.forClass(Contrat.class);
        verify(contractUseCase).update(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo(id);
        assertThat(captor.getValue().getDateFin()).isEqualTo(LocalDate.of(2027, 2, 5));
        // La conservation du statut est une règle du domaine : l'adapter ne relit pas le contrat.
        verify(contractUseCase, never()).read(any());
    }

    @Test
    void update_contratNonModifiable_422() throws Exception {
        when(contractUseCase.update(any())).thenThrow(new ContratNonModifiableException("Seul un contrat EN_ATTENTE peut être modifié"));

        mockMvc.perform(put("/api/v1/contrats/{id}", UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON).content(body("2027-02-01", "2027-02-05")))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void delete_contratEnCours_422() throws Exception {
        ContractId id = ContractId.generate();
        doThrow(new ContratNonModifiableException("Contrat en cours")).when(contractUseCase).delete(id);

        mockMvc.perform(delete("/api/v1/contrats/{id}", id.valeur()))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("ContratNonModifiableException"));
    }

    @Test
    void start_finish_cancel_delegentAuPortIn() throws Exception {
        ContractId id = ContractId.generate();
        when(contractUseCase.start(id)).thenReturn(contrat(id, StatutContrat.EN_COURS));
        when(contractUseCase.finish(id)).thenReturn(contrat(id, StatutContrat.TERMINE));
        when(contractUseCase.cancel(id)).thenReturn(contrat(id, StatutContrat.ANNULE));

        mockMvc.perform(post("/api/v1/contrats/{id}/demarrage", id.valeur()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("EN_COURS"));
        mockMvc.perform(post("/api/v1/contrats/{id}/cloture", id.valeur()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("TERMINE"));
        mockMvc.perform(post("/api/v1/contrats/{id}/annulation", id.valeur()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("ANNULE"));
    }

    @Test
    void mauvaiseMethodeHttp_405() throws Exception {
        mockMvc.perform(get("/api/v1/contrats/{id}/demarrage", UUID.randomUUID()))
                .andExpect(status().isMethodNotAllowed());
    }
}
