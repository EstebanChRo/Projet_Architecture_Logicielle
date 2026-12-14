package com.architecture.adapter.scheduler;

import com.architecture.port.in.ContractUseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContratSchedulerTest {
    @Mock
    private ContractUseCase contractUseCase;

    @Test
    void marksLateContractsBeforeCancellingContractsWithUnreturnedVehicleThenRunsSafetyNet() {
        when(contractUseCase.markLateContracts()).thenReturn(List.of());
        when(contractUseCase.cancelContractsWithUnreturnedVehicle()).thenReturn(List.of());
        when(contractUseCase.cancelExpiredPendingContracts()).thenReturn(List.of());
        when(contractUseCase.cancelPendingContractsOfDamagedVehicles()).thenReturn(List.of());
        ContratScheduler scheduler = new ContratScheduler(contractUseCase);

        scheduler.traiterContrats();

        InOrder inOrder = inOrder(contractUseCase);
        inOrder.verify(contractUseCase).markLateContracts();
        inOrder.verify(contractUseCase).cancelContractsWithUnreturnedVehicle();
        inOrder.verify(contractUseCase).cancelExpiredPendingContracts();
        inOrder.verify(contractUseCase).cancelPendingContractsOfDamagedVehicles();
        verifyNoMoreInteractions(contractUseCase);
    }

    @Test
    void skipsCancellationButStillRunsSafetyNetWhenMarkingLateContractsFails() {
        when(contractUseCase.markLateContracts()).thenThrow(new IllegalStateException("Échec du domaine"));
        when(contractUseCase.cancelPendingContractsOfDamagedVehicles()).thenReturn(List.of());
        ContratScheduler scheduler = new ContratScheduler(contractUseCase);

        scheduler.traiterContrats();

        verify(contractUseCase).markLateContracts();
        verify(contractUseCase).cancelExpiredPendingContracts();
        verify(contractUseCase).cancelPendingContractsOfDamagedVehicles();
        verifyNoMoreInteractions(contractUseCase);
    }

    @Test
    void doesNotPropagateCancellationFailure() {
        when(contractUseCase.markLateContracts()).thenReturn(List.of());
        when(contractUseCase.cancelContractsWithUnreturnedVehicle())
                .thenThrow(new IllegalStateException("Échec du domaine"));
        when(contractUseCase.cancelPendingContractsOfDamagedVehicles()).thenReturn(List.of());
        ContratScheduler scheduler = new ContratScheduler(contractUseCase);

        scheduler.traiterContrats();

        verify(contractUseCase).markLateContracts();
        verify(contractUseCase).cancelContractsWithUnreturnedVehicle();
        verify(contractUseCase).cancelExpiredPendingContracts();
        verify(contractUseCase).cancelPendingContractsOfDamagedVehicles();
        verifyNoMoreInteractions(contractUseCase);
    }

    @Test
    void doesNotPropagateSafetyNetFailure() {
        when(contractUseCase.markLateContracts()).thenReturn(List.of());
        when(contractUseCase.cancelContractsWithUnreturnedVehicle()).thenReturn(List.of());
        when(contractUseCase.cancelPendingContractsOfDamagedVehicles())
                .thenThrow(new IllegalStateException("Échec du domaine"));
        ContratScheduler scheduler = new ContratScheduler(contractUseCase);

        scheduler.traiterContrats();

        verify(contractUseCase).markLateContracts();
        verify(contractUseCase).cancelContractsWithUnreturnedVehicle();
        verify(contractUseCase).cancelExpiredPendingContracts();
        verify(contractUseCase).cancelPendingContractsOfDamagedVehicles();
        verifyNoMoreInteractions(contractUseCase);
    }

    @Test
    void executesNormallyOnTheCycleAfterAFailure() {
        when(contractUseCase.markLateContracts())
                .thenThrow(new IllegalStateException("Échec du domaine"))
                .thenReturn(List.of());
        when(contractUseCase.cancelContractsWithUnreturnedVehicle()).thenReturn(List.of());
        when(contractUseCase.cancelPendingContractsOfDamagedVehicles()).thenReturn(List.of());
        ContratScheduler scheduler = new ContratScheduler(contractUseCase);

        scheduler.traiterContrats();
        scheduler.traiterContrats();

        verify(contractUseCase, times(2)).markLateContracts();
        verify(contractUseCase).cancelContractsWithUnreturnedVehicle();
        verify(contractUseCase, times(2)).cancelExpiredPendingContracts();
        verify(contractUseCase, times(2)).cancelPendingContractsOfDamagedVehicles();
        verifyNoMoreInteractions(contractUseCase);
    }

    @Test
    void doesNotPropagateExpiredBookingCancellationFailure() {
        when(contractUseCase.markLateContracts()).thenReturn(List.of());
        when(contractUseCase.cancelContractsWithUnreturnedVehicle()).thenReturn(List.of());
        when(contractUseCase.cancelExpiredPendingContracts())
                .thenThrow(new IllegalStateException("Échec du domaine"));
        when(contractUseCase.cancelPendingContractsOfDamagedVehicles()).thenReturn(List.of());
        ContratScheduler scheduler = new ContratScheduler(contractUseCase);

        scheduler.traiterContrats();

        verify(contractUseCase).markLateContracts();
        verify(contractUseCase).cancelContractsWithUnreturnedVehicle();
        verify(contractUseCase).cancelExpiredPendingContracts();
        verify(contractUseCase).cancelPendingContractsOfDamagedVehicles();
        verifyNoMoreInteractions(contractUseCase);
    }
}
