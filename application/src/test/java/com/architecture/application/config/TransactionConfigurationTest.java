package com.architecture.application.config;

import com.mongodb.MongoException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.TransientMongoDbException;
import org.springframework.transaction.TransactionSystemException;

import static org.assertj.core.api.Assertions.assertThat;

class TransactionConfigurationTest {

    @Test
    void writeConflictTranslatedBySpringIsTransient() {
        assertThat(TransactionConfiguration.estErreurTransitoire(
                new TransientMongoDbException("WriteConflict", new MongoException("WriteConflict")))).isTrue();
    }

    @Test
    void commitFailureLabelledTransientByMongoIsTransient() {
        MongoException conflit = new MongoException(112, "WriteConflict");
        conflit.addLabel(MongoException.TRANSIENT_TRANSACTION_ERROR_LABEL);

        assertThat(TransactionConfiguration.estErreurTransitoire(
                new TransactionSystemException("Could not commit Mongo transaction", conflit))).isTrue();
    }

    @Test
    void otherFailuresAreNotTransient() {
        assertThat(TransactionConfiguration.estErreurTransitoire(new DuplicateKeyException("doublon"))).isFalse();
        assertThat(TransactionConfiguration.estErreurTransitoire(
                new TransactionSystemException("échec", new MongoException("autre")))).isFalse();
    }
}
