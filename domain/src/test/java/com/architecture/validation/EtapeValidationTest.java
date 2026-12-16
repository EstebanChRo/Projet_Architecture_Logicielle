package com.architecture.validation;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EtapeValidationTest {

    @Test
    void runsStepsInLinkingOrder() {
        List<String> trace = new ArrayList<>();
        EtapeValidation<String> chaine = etape("a", trace).puis(etape("b", trace)).puis(etape("c", trace));

        chaine.valider("demande");

        assertEquals(List.of("a", "b", "c"), trace);
    }

    @Test
    void stopsAtFirstFailingStep() {
        List<String> trace = new ArrayList<>();
        EtapeValidation<String> chaine = etape("a", trace)
                .puis(new EtapeValidation<>() {
                    @Override
                    protected void verifier(String aValider) {
                        trace.add("refus");
                        throw new IllegalStateException("règle non respectée");
                    }
                })
                .puis(etape("c", trace));

        assertThrows(IllegalStateException.class, () -> chaine.valider("demande"));
        assertEquals(List.of("a", "refus"), trace);
    }

    @Test
    void validatingManyTimesDoesNotChangeTheChain() {
        List<String> trace = new ArrayList<>();
        EtapeValidation<String> chaine = etape("a", trace).puis(etape("b", trace));

        chaine.valider("premiere");
        chaine.valider("seconde");

        assertEquals(List.of("a", "b", "a", "b"), trace);
    }

    @Test
    void refusesStepLinkedToItself() {
        EtapeValidation<String> etape = etape("a", new ArrayList<>());

        assertThrows(IllegalArgumentException.class, () -> etape.puis(etape));
    }

    private static EtapeValidation<String> etape(String nom, List<String> trace) {
        return new EtapeValidation<>() {
            @Override
            protected void verifier(String aValider) {
                trace.add(nom);
            }
        };
    }
}
