package com.architecture.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntitesIdentityTest {
    @Test
    void clientAndContractRequireIds() {
        assertThrows(IllegalArgumentException.class, () -> client(null, "Alice", "Martin"));
        assertThrows(IllegalArgumentException.class, () -> client(" ", "Alice", "Martin"));
        assertThrows(IllegalArgumentException.class, () -> contrat(null, "AB-123-CD", StatutContrat.EN_ATTENTE));
        assertThrows(IllegalArgumentException.class, () -> contrat(" ", "AB-123-CD", StatutContrat.EN_ATTENTE));
    }

    @Test
    void entitiesWithSameIdHaveStableEqualityAndHashCode() {
        Client alice = client("client-1", "Alice", "Martin");
        Client renamed = client("client-1", "Alicia", "Durand");
        assertEquals(alice, renamed);
        assertEquals(alice.hashCode(), renamed.hashCode());

        Contrat pending = contrat("contrat-1", "ab-123-cd", StatutContrat.EN_ATTENTE);
        Contrat started = contrat("contrat-1", "XY-987-ZT", StatutContrat.EN_COURS);
        Set<Contrat> contrats = new HashSet<>();
        contrats.add(pending);
        pending.demarrer();
        assertEquals(started, pending);
        assertEquals(started.hashCode(), pending.hashCode());
        assertTrue(contrats.contains(pending));

        Vehicule disponible = vehicule("ab-123-cd", StatutVehicule.DISPONIBLE);
        Vehicule enPanne = vehicule("AB-123-CD", StatutVehicule.EN_PANNE);
        assertEquals(disponible, enPanne);
        assertEquals(disponible.hashCode(), enPanne.hashCode());
        assertFalse(disponible.equals(vehicule("XY-987-ZT", StatutVehicule.DISPONIBLE)));
    }

    @Test
    void contractNormalizesVehicleId() {
        assertEquals("AB-123-CD",
                contrat("contrat-1", "ab-123-cd", StatutContrat.EN_ATTENTE).getVehiculeId());
    }

    private Client client(String id, String prenom, String nom) {
        return new Client(id, prenom, nom, LocalDate.of(1990, 1, 1), "AB123", "1 rue de Paris");
    }

    private Contrat contrat(String id, String vehiculeId, StatutContrat statut) {
        return new Contrat(id, "client-1", vehiculeId, LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 1, 5), statut);
    }

    private Vehicule vehicule(String immatriculation, StatutVehicule statut) {
        return new Vehicule(immatriculation, "Marque", "Modele", "Essence", "Noir",
                LocalDate.of(2020, 1, 1), statut);
    }
}
