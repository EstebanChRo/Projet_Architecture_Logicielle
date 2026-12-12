package com.architecture.model;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValueObjectsTest {
    @Test
    void uuidIdsRoundTripThroughString() {
        ClientId clientId = ClientId.generate();
        ContractId contractId = ContractId.generate();

        assertEquals(clientId, ClientId.fromString(clientId.toString()));
        assertEquals(contractId, ContractId.fromString(contractId.toString()));
        assertEquals(clientId.valeur().toString(), clientId.toString());
    }

    @Test
    void generatedIdsAreDistinct() {
        assertNotEquals(ClientId.generate(), ClientId.generate());
        assertNotEquals(ContractId.generate(), ContractId.generate());
    }

    @Test
    void uuidIdsRejectMissingOrMalformedValues() {
        assertThrows(IllegalArgumentException.class, () -> new ClientId(null));
        assertThrows(IllegalArgumentException.class, () -> new ContractId(null));
        assertThrows(IllegalArgumentException.class, () -> ClientId.fromString(null));
        assertThrows(IllegalArgumentException.class, () -> ClientId.fromString(" "));
        assertThrows(IllegalArgumentException.class, () -> ContractId.fromString("pas-un-uuid"));
    }

    @Test
    void textValueObjectsAreTrimmedAndUpperCased() {
        assertEquals("AB-123-CD", new Immatriculation("  ab-123-cd ").valeur());
        assertEquals(new Immatriculation("AB-123-CD"), new Immatriculation("ab-123-cd"));
        assertEquals("AB-123-CD", new Immatriculation("ab-123-cd").toString());

        assertEquals("AB123", new NumPermis(" ab123 ").valeur());
        assertEquals(new NumPermis("AB123"), new NumPermis("ab123"));
    }

    @Test
    void immatriculationAcceptsAnySeparatorAndStoresCanonicalForm() {
        assertEquals("AB-123-CD", new Immatriculation("AB123CD").valeur());
        assertEquals("AB-123-CD", new Immatriculation("ab 123 cd").valeur());
        assertEquals("AB-123-CD", new Immatriculation(" ab - 123 - cd ").valeur());
        assertEquals(new Immatriculation("AB123CD"), new Immatriculation("AB-123-CD"));
    }

    @Test
    void immatriculationRejectsNonSivFormats() {
        assertThrows(IllegalArgumentException.class, () -> new Immatriculation("123 ABC 75"));   // ancien format FNI
        assertThrows(IllegalArgumentException.class, () -> new Immatriculation("AB-12-CD"));     // trop court
        assertThrows(IllegalArgumentException.class, () -> new Immatriculation("AB-1234-CD"));   // trop long
        assertThrows(IllegalArgumentException.class, () -> new Immatriculation("A1-123-CD"));    // chiffre à la place d'une lettre
        assertThrows(IllegalArgumentException.class, () -> new Immatriculation("AB-12C-CD"));    // lettre à la place d'un chiffre
        assertThrows(IllegalArgumentException.class, () -> new Immatriculation("AB-000-CD"));    // bloc 000 non attribué
        assertThrows(IllegalArgumentException.class, () -> new Immatriculation("IB-123-CD"));    // lettre I exclue
        assertThrows(IllegalArgumentException.class, () -> new Immatriculation("AB-123-CO"));    // lettre O exclue
        assertThrows(IllegalArgumentException.class, () -> new Immatriculation("AU-123-CD"));    // lettre U exclue
        assertThrows(IllegalArgumentException.class, () -> new Immatriculation("AB_123_CD"));    // séparateur non accepté
    }

    @Test
    void textValueObjectsRejectMissingOrBlankValues() {
        assertThrows(IllegalArgumentException.class, () -> new Immatriculation(null));
        assertThrows(IllegalArgumentException.class, () -> new Immatriculation("  "));
        assertThrows(IllegalArgumentException.class, () -> new NumPermis(null));
        assertThrows(IllegalArgumentException.class, () -> new NumPermis(""));
    }

    @Test
    void idsOfDifferentTypesAreNeverEqual() {
        UUID uuid = UUID.randomUUID();
        assertNotEquals(new ClientId(uuid), new ContractId(uuid));
    }
}
