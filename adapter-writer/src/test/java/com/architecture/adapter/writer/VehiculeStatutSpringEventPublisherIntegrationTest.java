package com.architecture.adapter.writer;

import com.architecture.event.VehiculeEnPanneEvent;
import com.architecture.exception.RessourceIntrouvableException;
import com.architecture.model.Immatriculation;
import com.architecture.model.StatutVehicule;
import com.architecture.port.out.VehiculeStatutEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.event.EventListener;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Vérifie, dans un contexte Spring minimal, que le port out publie sur le bus en mémoire :
 * un listener reçoit l'événement du domaine de façon synchrone, et son exception remonte à l'émetteur.
 */
@SpringJUnitConfig(VehiculeStatutSpringEventPublisherIntegrationTest.TestConfig.class)
class VehiculeStatutSpringEventPublisherIntegrationTest {
    private static final VehiculeEnPanneEvent EVENT = new VehiculeEnPanneEvent(
            new Immatriculation("AB-123-CD"), StatutVehicule.DISPONIBLE, Instant.parse("2026-03-15T10:00:00Z"));

    @Autowired
    private VehiculeStatutEventPublisher publisher;

    @Autowired
    private RecordingListener listener;

    @BeforeEach
    void reset() {
        listener.received.clear();
        listener.failure = null;
    }

    @Test
    void deliversEventSynchronouslyToSpringListeners() {
        publisher.publish(EVENT);

        assertThat(listener.received).containsExactly(EVENT);
        assertThat(listener.threads).containsOnly(Thread.currentThread());
    }

    @Test
    void propagatesListenerExceptionToTheEmitter() {
        RessourceIntrouvableException failure = new RessourceIntrouvableException("Véhicule introuvable");
        listener.failure = failure;

        assertThatThrownBy(() -> publisher.publish(EVENT)).isSameAs(failure);
    }

    @Configuration
    @Import(VehiculeStatutSpringEventPublisher.class)
    static class TestConfig {
        @Bean
        RecordingListener recordingListener() {
            return new RecordingListener();
        }
    }

    static class RecordingListener {
        private final List<VehiculeEnPanneEvent> received = new ArrayList<>();
        private final List<Thread> threads = new ArrayList<>();
        private RuntimeException failure;

        @EventListener
        void on(VehiculeEnPanneEvent event) {
            received.add(event);
            threads.add(Thread.currentThread());
            if (failure != null) {
                throw failure;
            }
        }
    }
}
