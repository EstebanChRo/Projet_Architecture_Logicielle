package com.architecture.validation;

import com.architecture.validation.contrat.AbsenceChevauchementEtape;
import com.architecture.validation.contrat.ClientMajeurEtape;
import com.architecture.validation.contrat.DateDebutNonPasseeEtape;
import com.architecture.validation.contrat.DemandeReservation;
import com.architecture.validation.contrat.VehiculeLouableEtape;

import java.util.Objects;

/**
 * Règles de validation d'une réservation (création ou modification d'un contrat).
 * <p>
 * Pattern Chain of Responsibility : les règles sont des étapes ({@link EtapeValidation}) assemblées une
 * seule fois, dans ce constructeur, puis seulement parcourues. Ce validator est une instance unique,
 * partagée entre les requêtes : la chaîne n'est jamais exposée ni modifiée après sa construction.
 * <p>
 * Ordre des étapes : les règles qui ne regardent que la demande d'abord, le chevauchement, qui compare
 * aux autres contrats, en dernier. La première règle non respectée arrête la validation.
 */
public class ContratValidator {
    private final EtapeValidation<DemandeReservation> chaineReservation;

    public ContratValidator(VehiculeValidator vehiculeValidator) {
        Objects.requireNonNull(vehiculeValidator, "Le validateur de véhicule est obligatoire");
        EtapeValidation<DemandeReservation> tete = new DateDebutNonPasseeEtape();
        this.chaineReservation = tete
                .puis(new ClientMajeurEtape())
                .puis(new VehiculeLouableEtape(vehiculeValidator))
                .puis(new AbsenceChevauchementEtape());
    }

    public void validerReservation(DemandeReservation demande) {
        chaineReservation.valider(demande);
    }
}
