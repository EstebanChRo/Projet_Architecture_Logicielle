package com.architecture.application.transaction;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionOperations;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Exécute une opération dans une transaction et la rejoue entièrement en cas d'erreur transitoire.
 * <p>
 * Une erreur transitoire signale un conflit avec une autre transaction (typiquement deux écritures sur
 * le même document). Rejouer l'opération entière est sûr : elle relit l'état à jour et le domaine
 * applique de nouveau ses règles. Pour deux réservations concurrentes du même véhicule, la seconde voit
 * alors la première et est refusée pour chevauchement.
 * <p>
 * Si une transaction est déjà ouverte (appel imbriqué, par exemple depuis un listener), l'opération
 * s'y joint sans rejeu : c'est à la transaction la plus externe de rejouer.
 * <p>
 * Pattern Strategy : la manière d'ouvrir une transaction ({@link TransactionOperations}) et le critère
 * d'erreur transitoire ({@code Predicate<Throwable>}) sont reçus par constructeur. L'exécuteur ne sait
 * rien de MongoDB : {@code TransactionConfiguration} lui fournit ces deux stratégies, un test peut lui en
 * donner d'autres.
 */
public class ExecuteurTransactionnel {
    private static final Logger LOGGER = LoggerFactory.getLogger(ExecuteurTransactionnel.class);
    private static final int DOUBLEMENTS_MAX = 5;

    private final TransactionOperations transactions;
    private final Predicate<Throwable> erreurTransitoire;
    private final int tentativesMax;
    private final Duration attenteInitiale;

    public ExecuteurTransactionnel(
            TransactionOperations transactions,
            Predicate<Throwable> erreurTransitoire,
            int tentativesMax,
            Duration attenteInitiale) {
        this.transactions = Objects.requireNonNull(transactions, "Les opérations transactionnelles sont obligatoires");
        this.erreurTransitoire = Objects.requireNonNull(erreurTransitoire, "Le critère d'erreur transitoire est obligatoire");
        if (tentativesMax < 1) {
            throw new IllegalArgumentException("Il faut au moins une tentative");
        }
        this.tentativesMax = tentativesMax;
        this.attenteInitiale = Objects.requireNonNull(attenteInitiale, "L'attente initiale est obligatoire");
    }

    public <T> T executer(Supplier<T> operation) {
        Objects.requireNonNull(operation, "L'opération est obligatoire");
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            return operation.get();
        }
        for (int tentative = 1; ; tentative++) {
            try {
                return transactions.execute(status -> operation.get());
            } catch (RuntimeException exception) {
                if (tentative >= tentativesMax || !erreurTransitoire.test(exception)) {
                    throw exception;
                }
                LOGGER.debug("Conflit transactionnel (tentative {}/{}), opération rejouée : {}",
                        tentative, tentativesMax, exception.getMessage());
                attendre(tentative, exception);
            }
        }
    }

    public void executer(Runnable operation) {
        Objects.requireNonNull(operation, "L'opération est obligatoire");
        executer(() -> {
            operation.run();
            return null;
        });
    }

    /**
     * Attente exponentielle (plafonnée à 32 fois l'attente initiale) avec gigue, pour que les
     * transactions en conflit ne se rejouent pas en même temps.
     */
    private void attendre(int tentative, RuntimeException conflit) {
        long base = attenteInitiale.toMillis() << Math.min(tentative - 1, DOUBLEMENTS_MAX);
        long attente = base + ThreadLocalRandom.current().nextLong(base + 1);
        try {
            Thread.sleep(attente);
        } catch (InterruptedException interruption) {
            Thread.currentThread().interrupt();
            conflit.addSuppressed(interruption);
            throw conflit;
        }
    }
}
