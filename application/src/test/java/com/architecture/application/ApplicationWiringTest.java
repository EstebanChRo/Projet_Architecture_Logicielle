package com.architecture.application;

import com.architecture.adapter.listener.VehiculeEnPanneEventListener;
import com.architecture.adapter.mongo.providers.ClientMongoPersistenceProvider;
import com.architecture.adapter.mongo.providers.ContratMongoPersistenceProvider;
import com.architecture.adapter.mongo.providers.VehiculeMongoPersistenceProvider;
import com.architecture.adapter.scheduler.ContratScheduler;
import com.architecture.adapter.writer.VehiculeStatutSpringEventPublisher;
import com.architecture.application.transaction.TransactionalContractUseCaseDecorator;
import com.architecture.port.in.ClientUseCase;
import com.architecture.port.in.ContractUseCase;
import com.architecture.port.in.VehiculeUseCase;
import com.architecture.port.out.ClientPersistenceProvider;
import com.architecture.port.out.ContratPersistenceProvider;
import com.architecture.port.out.VehiculePersistenceProvider;
import com.architecture.port.out.VehiculeStatutEventPublisher;
import com.architecture.rest.client.ClientController;
import com.architecture.rest.common.RestExceptionHandler;
import com.architecture.rest.contrat.ContratController;
import com.architecture.rest.vehicule.VehiculeController;
import com.architecture.service.ClientService;
import com.architecture.service.VehiculeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.data.mongodb.MongoTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Clock;
import java.time.ZoneId;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Démarre le contexte Spring complet et vérifie que chaque port est câblé sur la bonne implémentation.
 * <p>
 * MongoDB n'est pas nécessaire : le client Mongo ne se connecte qu'à la première requête, la création
 * des index au démarrage et le scheduler sont désactivés pour ce test.
 */
@SpringBootTest(properties = {
        "spring.data.mongodb.auto-index-creation=false",
        "scheduler.actif=false"
})
class ApplicationWiringTest {

    @Autowired
    private ApplicationContext context;

    @Test
    void exposesEachDomainServiceOnlyThroughItsPortIn() {
        assertThat(singleBean(ClientUseCase.class)).isInstanceOf(ClientService.class);
        assertThat(singleBean(ContractUseCase.class)).isInstanceOf(TransactionalContractUseCaseDecorator.class);
        assertThat(singleBean(VehiculeUseCase.class)).isInstanceOf(VehiculeService.class);
    }

    @Test
    void wiresEachPortOutToItsAdapter() {
        assertThat(singleBean(ClientPersistenceProvider.class)).isInstanceOf(ClientMongoPersistenceProvider.class);
        assertThat(singleBean(ContratPersistenceProvider.class)).isInstanceOf(ContratMongoPersistenceProvider.class);
        assertThat(singleBean(VehiculePersistenceProvider.class)).isInstanceOf(VehiculeMongoPersistenceProvider.class);
        assertThat(singleBean(VehiculeStatutEventPublisher.class))
                .isInstanceOf(VehiculeStatutSpringEventPublisher.class);
    }

    @Test
    void registersInboundAdapters() {
        singleBean(ClientController.class);
        singleBean(VehiculeController.class);
        singleBean(ContratController.class);
        singleBean(RestExceptionHandler.class);
        singleBean(VehiculeEnPanneEventListener.class);
        singleBean(ContratScheduler.class);
    }

    @Test
    void wiresMongoTransactionManager() {
        assertThat(singleBean(PlatformTransactionManager.class)).isInstanceOf(MongoTransactionManager.class);
    }

    @Test
    void providesDomainClockInConfiguredTimeZone() {
        assertThat(singleBean(Clock.class).getZone()).isEqualTo(ZoneId.of("Europe/Paris"));
    }

    private <T> T singleBean(Class<T> type) {
        Map<String, T> beans = context.getBeansOfType(type);
        assertThat(beans).as("Beans de type %s", type.getSimpleName()).hasSize(1);
        return beans.values().iterator().next();
    }
}
