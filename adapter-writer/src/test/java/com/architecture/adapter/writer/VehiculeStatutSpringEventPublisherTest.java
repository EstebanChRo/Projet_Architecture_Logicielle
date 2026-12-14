package com.architecture.adapter.writer;

import com.architecture.event.VehiculeEnPanneEvent;
import com.architecture.model.Immatriculation;
import com.architecture.model.StatutVehicule;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@ExtendWith(MockitoExtension.class)
class VehiculeStatutSpringEventPublisherTest {
    private static final VehiculeEnPanneEvent EVENT = new VehiculeEnPanneEvent(
            new Immatriculation("AB-123-CD"), StatutVehicule.EN_LOCATION, Instant.parse("2026-03-15T10:00:00Z"));

    @Mock
    private ApplicationEventPublisher applicationEventPublisher;

    @InjectMocks
    private VehiculeStatutSpringEventPublisher publisher;

    @Test
    void publishesDomainEventAsIsOnSpringBus() {
        publisher.publish(EVENT);

        verify(applicationEventPublisher).publishEvent(EVENT);
        verifyNoMoreInteractions(applicationEventPublisher);
    }

    @Test
    void propagatesListenerFailureUnchanged() {
        IllegalStateException failure = new IllegalStateException("Échec du listener");
        doThrow(failure).when(applicationEventPublisher).publishEvent(EVENT);

        assertThatThrownBy(() -> publisher.publish(EVENT)).isSameAs(failure);
    }

    @Test
    void rejectsNullEvent() {
        assertThatThrownBy(() -> publisher.publish(null)).isInstanceOf(NullPointerException.class);
        verifyNoInteractions(applicationEventPublisher);
    }
}
