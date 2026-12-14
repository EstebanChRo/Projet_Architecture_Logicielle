package com.architecture.adapter.listener;

import com.architecture.event.VehiculeEnPanneEvent;
import com.architecture.exception.RessourceIntrouvableException;
import com.architecture.model.ClientId;
import com.architecture.model.ContractId;
import com.architecture.model.Contrat;
import com.architecture.model.Immatriculation;
import com.architecture.model.StatutContrat;
import com.architecture.model.StatutVehicule;
import com.architecture.port.in.ContractUseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VehiculeEnPanneEventListenerTest {
    private static final Immatriculation IMMATRICULATION = new Immatriculation("AB-123-CD");
    private static final Instant DATE_DECLARATION = Instant.parse("2026-03-15T10:00:00Z");

    @Mock
    private ContractUseCase contractUseCase;

    @InjectMocks
    private VehiculeEnPanneEventListener listener;

    @Test
    void delegatesCancellationOfPendingContractsToContractUseCase() {
        Contrat annule = new Contrat(ContractId.generate(), ClientId.generate(), IMMATRICULATION,
                LocalDate.of(2026, 3, 20), LocalDate.of(2026, 3, 25), StatutContrat.ANNULE);
        when(contractUseCase.cancelPendingContractsOfDamagedVehicle(IMMATRICULATION))
                .thenReturn(List.of(annule));

        listener.onVehiculeEnPanne(new VehiculeEnPanneEvent(
                IMMATRICULATION, StatutVehicule.DISPONIBLE, DATE_DECLARATION));

        verify(contractUseCase).cancelPendingContractsOfDamagedVehicle(IMMATRICULATION);
        verifyNoMoreInteractions(contractUseCase);
    }

    @Test
    void stillDelegatesWhenARunningRentalIsImpacted() {
        when(contractUseCase.cancelPendingContractsOfDamagedVehicle(IMMATRICULATION))
                .thenReturn(List.of());

        listener.onVehiculeEnPanne(new VehiculeEnPanneEvent(
                IMMATRICULATION, StatutVehicule.EN_LOCATION, DATE_DECLARATION));

        verify(contractUseCase).cancelPendingContractsOfDamagedVehicle(IMMATRICULATION);
        verifyNoMoreInteractions(contractUseCase);
    }

    @Test
    void propagatesUseCaseFailureToThePublisher() {
        RessourceIntrouvableException failure = new RessourceIntrouvableException("Véhicule introuvable");
        when(contractUseCase.cancelPendingContractsOfDamagedVehicle(IMMATRICULATION)).thenThrow(failure);

        assertThatThrownBy(() -> listener.onVehiculeEnPanne(new VehiculeEnPanneEvent(
                IMMATRICULATION, StatutVehicule.DISPONIBLE, DATE_DECLARATION)))
                .isSameAs(failure);
    }
}
