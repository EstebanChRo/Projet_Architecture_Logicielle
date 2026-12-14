package com.architecture.adapter.scheduler;

import com.architecture.port.in.ContractUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.TestPropertySource;

import java.time.Duration;
import java.util.List;

import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringJUnitConfig(ContratSchedulerIntegrationTest.SchedulerTestConfiguration.class)
@TestPropertySource(properties = "scheduler.contrats.intervalle=PT0.1S")
class ContratSchedulerIntegrationTest {
    @MockitoBean
    private ContractUseCase contractUseCase;

    @Test
    void executesScheduledTaskAtLeastTwice() {
        when(contractUseCase.markLateContracts()).thenReturn(List.of());
        when(contractUseCase.cancelContractsWithUnreturnedVehicle()).thenReturn(List.of());
        when(contractUseCase.cancelPendingContractsOfDamagedVehicles()).thenReturn(List.of());

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            verify(contractUseCase, atLeast(2)).markLateContracts();
            verify(contractUseCase, atLeast(2)).cancelContractsWithUnreturnedVehicle();
            verify(contractUseCase, atLeast(2)).cancelPendingContractsOfDamagedVehicles();
        });
    }

    @Configuration(proxyBeanMethods = false)
    @EnableScheduling
    @Import(ContratScheduler.class)
    static class SchedulerTestConfiguration {
    }
}
