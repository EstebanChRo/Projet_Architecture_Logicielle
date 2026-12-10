package com.architecture.validation;

import com.architecture.model.Contrat;
import com.architecture.model.StatutContrat;
import com.architecture.model.StatutVehicule;
import com.architecture.model.Vehicule;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ContratValidatorTest {
    private final ContratValidator validator = new ContratValidator();

    @Test
    void rejectsOverlappingRentalForSameVehicleButAllowsDifferentVehicles() {
        Contrat existing = contrat("1", "client-1", "AB-123-CD",
                "2026-01-10", "2026-01-15", StatutContrat.EN_ATTENTE);
        Contrat overlapping = contrat("2", "client-2", "AB-123-CD",
                "2026-01-15", "2026-01-20", StatutContrat.EN_ATTENTE);
        Contrat otherVehicle = contrat("3", "client-2", "XY-987-ZT",
                "2026-01-10", "2026-01-20", StatutContrat.EN_ATTENTE);
        Contrat sameClientOtherVehicle = contrat("4", "client-1", "XY-987-ZT",
                "2026-01-10", "2026-01-20", StatutContrat.EN_ATTENTE);

        assertThrows(IllegalStateException.class,
                () -> validator.validerAbsenceChevauchement(overlapping, List.of(existing)));
        validator.validerAbsenceChevauchement(otherVehicle, List.of(existing));
        validator.validerAbsenceChevauchement(sameClientOtherVehicle, List.of(existing));
    }

    @Test
    void rejectsRentalOnBrokenVehicle() {
        Contrat contrat = contrat("1", "client-1", "AB-123-CD",
                "2026-01-10", "2026-01-15", StatutContrat.EN_ATTENTE);
        Vehicule enPanne = vehicule(StatutVehicule.EN_PANNE);

        assertThrows(IllegalStateException.class,
                () -> validator.validerCreation(contrat, enPanne, List.of()));
    }

    @Test
    void breakdownCancelsPendingContractsAndReturnsActiveOnesForAlert() {
        Vehicule enPanne = vehicule(StatutVehicule.EN_PANNE);
        Contrat enAttente = contrat("1", "client-1", "AB-123-CD",
                "2026-01-10", "2026-01-15", StatutContrat.EN_ATTENTE);
        Contrat enCours = contrat("2", "client-2", "AB-123-CD",
                "2026-01-10", "2026-01-15", StatutContrat.EN_COURS);

        List<Contrat> aAlerter = validator.traiterPanneVehicule(enPanne, List.of(enAttente, enCours));

        assertEquals(StatutContrat.ANNULE, enAttente.getStatutContrat());
        assertEquals(List.of(enCours), aAlerter);
    }

    @Test
    void overdueContractCancelsFollowingPendingContractForSameVehicle() {
        Contrat enRetard = contrat("1", "client-1", "AB-123-CD",
                "2026-01-01", "2026-01-05", StatutContrat.EN_COURS);
        Contrat suivantMemeVehicule = contrat("2", "client-2", "AB-123-CD",
                "2026-01-06", "2026-01-08", StatutContrat.EN_ATTENTE);
        Contrat autreVehicule = contrat("3", "client-3", "XY-987-ZT",
                "2026-01-06", "2026-01-08", StatutContrat.EN_ATTENTE);

        List<Contrat> annules = validator.traiterRetards(
                List.of(enRetard, suivantMemeVehicule, autreVehicule), LocalDate.of(2026, 1, 6));

        assertEquals(StatutContrat.EN_RETARD, enRetard.getStatutContrat());
        assertEquals(StatutContrat.ANNULE, suivantMemeVehicule.getStatutContrat());
        assertEquals(StatutContrat.EN_ATTENTE, autreVehicule.getStatutContrat());
        assertEquals(List.of(suivantMemeVehicule), annules);
        assertEquals(List.of(), validator.traiterRetards(
                List.of(enRetard, suivantMemeVehicule, autreVehicule), LocalDate.of(2026, 1, 7)));
    }

    private Contrat contrat(String id, String clientId, String vehiculeId,
                            String debut, String fin, StatutContrat statut) {
        return new Contrat(id, clientId, vehiculeId, LocalDate.parse(debut), LocalDate.parse(fin), statut);
    }

    private Vehicule vehicule(StatutVehicule statut) {
        return new Vehicule("AB-123-CD", "Marque", "Modele", "Essence", "Noir",
                LocalDate.of(2020, 1, 1), statut);
    }
}
