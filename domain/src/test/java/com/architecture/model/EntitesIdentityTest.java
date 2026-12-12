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
    void entitiesRequireIds() {
        assertThrows(IllegalArgumentException.class, () -> client(null, "Alice", "Martin"));
        assertThrows(IllegalArgumentException.class, () -> contrat(null, "AB-123-CD", StatutContrat.EN_ATTENTE));
        assertThrows(IllegalArgumentException.class, () -> vehicule(null, StatutVehicule.DISPONIBLE));
    }

    @Test
    void entitiesWithSameIdHaveStableEqualityAndHashCode() {
        ClientId clientId = ClientId.generate();
        Client alice = client(clientId, "Alice", "Martin");
        Client renamed = client(clientId, "Alicia", "Durand");
        assertEquals(alice, renamed);
        assertEquals(alice.hashCode(), renamed.hashCode());
        assertFalse(alice.equals(client(ClientId.generate(), "Alice", "Martin")));

        ContractId contratId = ContractId.generate();
        Contrat pending = contrat(contratId, "ab-123-cd", StatutContrat.EN_ATTENTE);
        Contrat started = contrat(contratId, "XY-987-ZT", StatutContrat.EN_COURS);
        Set<Contrat> contrats = new HashSet<>();
        contrats.add(pending);
        pending.demarrer();
        assertEquals(started, pending);
        assertEquals(started.hashCode(), pending.hashCode());
        assertTrue(contrats.contains(pending));

        Vehicule disponible = vehicule(new Immatriculation("ab-123-cd"), StatutVehicule.DISPONIBLE);
        Vehicule enPanne = vehicule(new Immatriculation("AB-123-CD"), StatutVehicule.EN_PANNE);
        assertEquals(disponible, enPanne);
        assertEquals(disponible.hashCode(), enPanne.hashCode());
        assertFalse(disponible.equals(vehicule(new Immatriculation("XY-987-ZT"), StatutVehicule.DISPONIBLE)));
    }

    @Test
    void contractKeepsNormalizedVehicleId() {
        assertEquals(new Immatriculation("AB-123-CD"),
                contrat(ContractId.generate(), "ab-123-cd", StatutContrat.EN_ATTENTE).getVehiculeId());
    }

    private Client client(ClientId id, String prenom, String nom) {
        return new Client(id, prenom, nom, LocalDate.of(1990, 1, 1), new NumPermis("AB123"), "1 rue de Paris");
    }

    private Contrat contrat(ContractId id, String vehiculeId, StatutContrat statut) {
        return new Contrat(id, ClientId.generate(), new Immatriculation(vehiculeId), LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 1, 5), statut);
    }

    private Vehicule vehicule(Immatriculation immatriculation, StatutVehicule statut) {
        return new Vehicule(immatriculation, "Marque", "Modele", "Essence", "Noir",
                LocalDate.of(2020, 1, 1), statut);
    }
}
