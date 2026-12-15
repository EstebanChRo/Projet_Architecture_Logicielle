package com.architecture.application;

import com.architecture.model.ClientId;
import com.architecture.model.ContractId;
import com.architecture.model.Contrat;
import com.architecture.model.Immatriculation;
import com.architecture.model.StatutContrat;
import com.architecture.model.StatutVehicule;
import com.architecture.model.Vehicule;
import com.architecture.port.in.VehiculeUseCase;
import com.architecture.port.out.ClientPersistenceProvider;
import com.architecture.port.out.ContratPersistenceProvider;
import com.architecture.port.out.VehiculePersistenceProvider;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.AdditionalAnswers.returnsFirstArg;

/**
 * Vérifie le câblage de bout en bout du cas "véhicule en panne" dans le contexte Spring réel :
 * domaine → port out writer → bus Spring → adapter listener → port in ContractUseCase → domaine.
 * Seules la persistance et les transactions sont simulées, pour ne pas dépendre de MongoDB.
 */
@SpringBootTest(properties = {
        "spring.data.mongodb.auto-index-creation=false",
        "scheduler.actif=false"
})
class VehiculeEnPanneFlowTest {
    private static final Immatriculation IMMATRICULATION = new Immatriculation("AB-123-CD");

    @Autowired
    private VehiculeUseCase vehiculeUseCase;

    @MockitoBean
    private VehiculePersistenceProvider vehiculePersistenceProvider;

    @MockitoBean
    private ContratPersistenceProvider contratPersistenceProvider;

    @MockitoBean
    private ClientPersistenceProvider clientPersistenceProvider;

    /** Pas de MongoDB : le gestionnaire de transactions simulé ne fait rien. */
    @MockitoBean
    private PlatformTransactionManager transactionManager;

    @Test
    void declaringVehicleDamagedCancelsItsPendingContractsThroughTheListener() {
        Vehicule vehicule = new Vehicule(IMMATRICULATION, "Peugeot", "208", "Essence", "Bleu",
                LocalDate.of(2024, 1, 10), StatutVehicule.DISPONIBLE);
        Contrat enAttente = new Contrat(ContractId.generate(), ClientId.generate(), IMMATRICULATION,
                LocalDate.now().plusDays(1), LocalDate.now().plusDays(3), StatutContrat.EN_ATTENTE);
        when(vehiculePersistenceProvider.findByImmatriculation(IMMATRICULATION)).thenReturn(Optional.of(vehicule));
        when(vehiculePersistenceProvider.save(any())).then(returnsFirstArg());
        when(contratPersistenceProvider.findByVehiculeId(IMMATRICULATION)).thenReturn(List.of(enAttente));
        when(contratPersistenceProvider.save(any())).then(returnsFirstArg());

        Vehicule enPanne = vehiculeUseCase.declareDamaged(IMMATRICULATION);

        assertThat(enPanne.getStatut()).isEqualTo(StatutVehicule.EN_PANNE);
        assertThat(enAttente.getStatutContrat()).isEqualTo(StatutContrat.ANNULE);
        verify(contratPersistenceProvider).save(enAttente);
    }
}
