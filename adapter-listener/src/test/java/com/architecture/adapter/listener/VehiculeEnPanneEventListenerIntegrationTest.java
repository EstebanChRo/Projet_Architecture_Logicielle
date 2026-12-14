package com.architecture.adapter.listener;

import com.architecture.event.VehiculeEnPanneEvent;
import com.architecture.model.Immatriculation;
import com.architecture.model.StatutVehicule;
import com.architecture.port.in.ContractUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Vérifie le câblage Spring : un {@link VehiculeEnPanneEvent} (record pur du domaine, transporté
 * par Spring dans un PayloadApplicationEvent) publié sur le bus atteint bien le listener,
 * de façon synchrone.
 */
@SpringJUnitConfig(VehiculeEnPanneEventListener.class)
class VehiculeEnPanneEventListenerIntegrationTest {
    private static final Immatriculation IMMATRICULATION = new Immatriculation("AB-123-CD");

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @MockitoBean
    private ContractUseCase contractUseCase;

    @Test
    void receivesVehiculeEnPanneEventPublishedOnSpringBus() {
        when(contractUseCase.cancelPendingContractsOfDamagedVehicle(IMMATRICULATION)).thenReturn(List.of());

        eventPublisher.publishEvent(new VehiculeEnPanneEvent(
                IMMATRICULATION, StatutVehicule.DISPONIBLE, Instant.parse("2026-03-15T10:00:00Z")));

        verify(contractUseCase).cancelPendingContractsOfDamagedVehicle(IMMATRICULATION);
    }

    @Test
    void ignoresUnrelatedEvents() {
        eventPublisher.publishEvent("événement sans rapport");

        verifyNoInteractions(contractUseCase);
    }
}
