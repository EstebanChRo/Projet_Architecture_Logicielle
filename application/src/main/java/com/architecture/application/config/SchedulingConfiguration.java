package com.architecture.application.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Active les tâches planifiées (adapter scheduler).
 * <p>
 * Désactivable par {@code scheduler.actif=false} : utile pour les tests, ou pour ne faire
 * tourner le scheduler que sur une seule instance lorsque l'application est déployée sur plusieurs
 * (le scheduler ne coordonne pas les instances entre elles).
 */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
@ConditionalOnProperty(name = "scheduler.actif", havingValue = "true", matchIfMissing = true)
public class SchedulingConfiguration {
}
