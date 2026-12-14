package com.architecture.application.transaction;

import com.architecture.exception.ChevauchementLocationException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.TransientDataAccessResourceException;
import org.springframework.transaction.support.TransactionOperations;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExecuteurTransactionnelTest {
    private static final int TENTATIVES_MAX = 3;

    private final ExecuteurTransactionnel executeur = new ExecuteurTransactionnel(
            TransactionOperations.withoutTransaction(),
            erreur -> erreur instanceof TransientDataAccessResourceException,
            TENTATIVES_MAX,
            Duration.ZERO);

    @Test
    void replaysOperationAfterTransientConflict() {
        AtomicInteger appels = new AtomicInteger();

        String resultat = executeur.executer(() -> {
            if (appels.incrementAndGet() < TENTATIVES_MAX) {
                throw new TransientDataAccessResourceException("WriteConflict");
            }
            return "ok";
        });

        assertThat(resultat).isEqualTo("ok");
        assertThat(appels).hasValue(TENTATIVES_MAX);
    }

    @Test
    void givesUpAfterMaximumAttempts() {
        AtomicInteger appels = new AtomicInteger();

        assertThatThrownBy(() -> executeur.executer(() -> {
            appels.incrementAndGet();
            throw new TransientDataAccessResourceException("WriteConflict");
        })).isInstanceOf(TransientDataAccessResourceException.class);
        assertThat(appels).hasValue(TENTATIVES_MAX);
    }

    @Test
    void neverReplaysBusinessRuleViolations() {
        AtomicInteger appels = new AtomicInteger();

        assertThatThrownBy(() -> executeur.executer(() -> {
            appels.incrementAndGet();
            throw new ChevauchementLocationException("Chevauchement");
        })).isInstanceOf(ChevauchementLocationException.class);
        assertThat(appels).hasValue(1);
    }
}
