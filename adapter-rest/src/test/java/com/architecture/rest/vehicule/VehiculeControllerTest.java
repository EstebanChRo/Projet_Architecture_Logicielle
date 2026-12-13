package com.architecture.rest.vehicule;

import com.architecture.exception.VehiculeAvecContratsActifsException;
import com.architecture.exception.VehiculeDejaExistantException;
import com.architecture.exception.VehiculeEnLocationException;
import com.architecture.model.Immatriculation;
import com.architecture.model.StatutVehicule;
import com.architecture.model.Vehicule;
import com.architecture.port.in.VehiculeUseCase;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.endsWith;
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

@WebMvcTest(VehiculeController.class)
class VehiculeControllerTest {

    private static final Immatriculation IMMAT = new Immatriculation("AB-123-CD");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private VehiculeUseCase vehiculeUseCase;

    private static Vehicule vehicule(StatutVehicule statut) {
        return new Vehicule(IMMAT, "Renault", "Clio", "Essence", "Rouge", LocalDate.of(2022, 3, 1), statut);
    }

    @Test
    void getOne_immatriculationNormalisee() throws Exception {
        when(vehiculeUseCase.read(IMMAT)).thenReturn(vehicule(StatutVehicule.DISPONIBLE));

        mockMvc.perform(get("/api/v1/vehicules/{immatriculation}", "ab123cd"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.immatriculation").value("AB-123-CD"))
                .andExpect(jsonPath("$.statut").value("DISPONIBLE"));
    }

    @Test
    void getOne_immatriculationInvalide_400() throws Exception {
        mockMvc.perform(get("/api/v1/vehicules/{immatriculation}", "XYZ"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("RequeteInvalide"));
        verifyNoInteractions(vehiculeUseCase);
    }

    @Test
    void create_201EtStatutDisponible() throws Exception {
        when(vehiculeUseCase.create(any())).thenAnswer(invocation -> invocation.getArgument(0));
        String body = """
                {"immatriculation": "ab 123 cd", "marque": "Renault", "modele": "Clio",
                 "motorisation": "Essence", "couleur": "Rouge", "dateAcquisition": "2022-03-01"}
                """;

        mockMvc.perform(post("/api/v1/vehicules").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/vehicules/AB-123-CD")))
                .andExpect(jsonPath("$.statut").value("DISPONIBLE"));
    }

    @Test
    void create_vehiculeDejaExistant_409() throws Exception {
        when(vehiculeUseCase.create(any())).thenThrow(new VehiculeDejaExistantException("Immatriculation déjà utilisée"));
        String body = """
                {"immatriculation": "AB-123-CD", "marque": "Renault", "modele": "Clio",
                 "motorisation": "Essence", "couleur": "Rouge", "dateAcquisition": "2022-03-01"}
                """;

        mockMvc.perform(post("/api/v1/vehicules").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void update_delegueAuPortInEtRenvoieLeStatutEnregistre() throws Exception {
        Vehicule enregistre = vehicule(StatutVehicule.EN_LOCATION);
        enregistre.modifierCaracteristiques("Renault", "Clio", "Hybride", "Bleu", LocalDate.of(2022, 3, 1));
        when(vehiculeUseCase.update(any())).thenReturn(enregistre);
        String body = """
                {"marque": "Renault", "modele": "Clio", "motorisation": "Hybride",
                 "couleur": "Bleu", "dateAcquisition": "2022-03-01"}
                """;

        mockMvc.perform(put("/api/v1/vehicules/{immatriculation}", "ab-123-cd").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.couleur").value("Bleu"))
                .andExpect(jsonPath("$.statut").value("EN_LOCATION"));

        ArgumentCaptor<Vehicule> captor = ArgumentCaptor.forClass(Vehicule.class);
        verify(vehiculeUseCase).update(captor.capture());
        assertThat(captor.getValue().getImmatriculation()).isEqualTo(IMMAT);
        assertThat(captor.getValue().getMotorisation()).isEqualTo("Hybride");
        // La conservation du statut est une règle du domaine : l'adapter ne relit pas le véhicule.
        verify(vehiculeUseCase, never()).read(any());
    }

    @Test
    void delete_vehiculeAvecContratsActifs_409() throws Exception {
        doThrow(new VehiculeAvecContratsActifsException("Contrats actifs")).when(vehiculeUseCase).delete(IMMAT);

        mockMvc.perform(delete("/api/v1/vehicules/{immatriculation}", "AB-123-CD"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VehiculeAvecContratsActifsException"));
    }

    @Test
    void delete_204() throws Exception {
        mockMvc.perform(delete("/api/v1/vehicules/{immatriculation}", "AB-123-CD"))
                .andExpect(status().isNoContent());
        verify(vehiculeUseCase).delete(IMMAT);
    }

    @Test
    void declareDamaged_retourneLeVehiculeEnPanne() throws Exception {
        when(vehiculeUseCase.declareDamaged(IMMAT)).thenReturn(vehicule(StatutVehicule.EN_PANNE));

        mockMvc.perform(post("/api/v1/vehicules/{immatriculation}/panne", "AB-123-CD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("EN_PANNE"));
    }

    @Test
    void declareRepaired_vehiculeEnLocation_422() throws Exception {
        when(vehiculeUseCase.declareRepaired(IMMAT)).thenThrow(new VehiculeEnLocationException("Véhicule en location"));

        mockMvc.perform(post("/api/v1/vehicules/{immatriculation}/reparation", "AB-123-CD"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("VehiculeEnLocationException"));
    }
}
