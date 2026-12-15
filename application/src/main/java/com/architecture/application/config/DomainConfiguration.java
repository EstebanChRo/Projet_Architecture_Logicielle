package com.architecture.application.config;

import com.architecture.application.transaction.ExecuteurTransactionnel;
import com.architecture.application.transaction.TransactionalContractUseCaseDecorator;
import com.architecture.port.in.ClientUseCase;
import com.architecture.port.in.ContractUseCase;
import com.architecture.port.in.VehiculeUseCase;
import com.architecture.port.out.ClientPersistenceProvider;
import com.architecture.port.out.ContratPersistenceProvider;
import com.architecture.port.out.VehiculePersistenceProvider;
import com.architecture.port.out.VehiculeStatutEventPublisher;
import com.architecture.service.ClientService;
import com.architecture.service.ContractService;
import com.architecture.service.VehiculeService;
import com.architecture.validation.ClientValidator;
import com.architecture.validation.ContratValidator;
import com.architecture.validation.VehiculeValidator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * Assemble le domaine : le domaine reste sans annotation Spring, ses services et validators sont
 * instanciés ici et reçoivent par constructeur les implémentations des ports out fournies par les
 * adapters (MongoDB, writer).
 * <p>
 * Chaque service est exposé uniquement sous son port in : les adapters in (REST, listener,
 * scheduler) ne peuvent injecter que {@link ClientUseCase}, {@link ContractUseCase} et
 * {@link VehiculeUseCase}, jamais l'implémentation concrète.
 * <p>
 * {@link ContractUseCase} est enveloppé dans {@link TransactionalContractUseCaseDecorator} : la frontière
 * transactionnelle reste hors du domaine.
 */
@Configuration(proxyBeanMethods = false)
public class DomainConfiguration {

    /**
     * Horloge unique du domaine : elle fixe la date du jour (retards, dates de début, etc.).
     * Le fuseau est explicite pour ne pas dépendre de celui du serveur ; un test peut remplacer ce bean
     * par une horloge fixe.
     * <p>
     * Pattern Strategy : le domaine dépend de l'abstraction {@link Clock}, et la façon d'obtenir la date
     * (horloge système ici, horloge fixe dans les tests) se change sans modifier les services.
     */
    @Bean
    Clock clock(@Value("${location.fuseau-horaire:Europe/Paris}") ZoneId fuseauHoraire) {
        return Clock.system(fuseauHoraire);
    }

    @Bean
    ClientValidator clientValidator() {
        return new ClientValidator();
    }

    @Bean
    VehiculeValidator vehiculeValidator() {
        return new VehiculeValidator();
    }

    @Bean
    ContratValidator contratValidator(VehiculeValidator vehiculeValidator) {
        return new ContratValidator(vehiculeValidator);
    }

    @Bean
    ClientUseCase clientUseCase(
            ClientPersistenceProvider clientPersistenceProvider,
            ContratPersistenceProvider contratPersistenceProvider,
            ClientValidator clientValidator,
            Clock clock) {
        return new ClientService(clientPersistenceProvider, contratPersistenceProvider, clientValidator, clock);
    }

    @Bean
    VehiculeUseCase vehiculeUseCase(
            VehiculePersistenceProvider vehiculePersistenceProvider,
            ContratPersistenceProvider contratPersistenceProvider,
            VehiculeStatutEventPublisher vehiculeStatutEventPublisher,
            VehiculeValidator vehiculeValidator,
            Clock clock) {
        return new VehiculeService(vehiculePersistenceProvider, contratPersistenceProvider,
                vehiculeStatutEventPublisher, vehiculeValidator, clock);
    }

    @Bean
    ContractUseCase contractUseCase(
            ContratPersistenceProvider contratPersistenceProvider,
            ClientPersistenceProvider clientPersistenceProvider,
            VehiculePersistenceProvider vehiculePersistenceProvider,
            ContratValidator contratValidator,
            Clock clock,
            ExecuteurTransactionnel executeurTransactionnel) {
        ContractService service = new ContractService(contratPersistenceProvider, clientPersistenceProvider,
                vehiculePersistenceProvider, contratValidator, clock);
        return new TransactionalContractUseCaseDecorator(service, executeurTransactionnel);
    }
}
