package com.architecture.application.config;

import com.architecture.application.transaction.ExecuteurTransactionnel;
import com.mongodb.MongoException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;

/**
 * Exécuteur transactionnel utilisé par les décorateurs des cas d'utilisation (voir
 * {@link DomainConfiguration}).
 * <p>
 * Le gestionnaire de transactions est fourni par l'adapter MongoDB. Une erreur est transitoire si
 * Spring l'a traduite en {@link TransientDataAccessException} (conflit d'écriture pendant la transaction),
 * ou si MongoDB l'a marquée {@code TransientTransactionError} (conflit détecté à la validation, que Spring
 * remonte enveloppé dans une {@code TransactionSystemException}).
 */
@Configuration(proxyBeanMethods = false)
public class TransactionConfiguration {
    private static final int TENTATIVES_MAX = 8;
    private static final Duration ATTENTE_INITIALE = Duration.ofMillis(20);

    @Bean
    ExecuteurTransactionnel executeurTransactionnel(PlatformTransactionManager transactionManager) {
        return new ExecuteurTransactionnel(
                new TransactionTemplate(transactionManager),
                TransactionConfiguration::estErreurTransitoire,
                TENTATIVES_MAX,
                ATTENTE_INITIALE);
    }

    static boolean estErreurTransitoire(Throwable erreur) {
        for (Throwable cause = erreur; cause != null; cause = cause.getCause()) {
            if (cause instanceof TransientDataAccessException) {
                return true;
            }
            if (cause instanceof MongoException mongoException
                    && mongoException.hasErrorLabel(MongoException.TRANSIENT_TRANSACTION_ERROR_LABEL)) {
                return true;
            }
        }
        return false;
    }
}
