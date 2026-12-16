package com.architecture.validation;

import java.util.Objects;

/**
 * Maillon d'une chaîne de validation.
 * <p>
 * Pattern Chain of Responsibility (GoF) : chaque étape vérifie une seule règle, puis passe l'objet à
 * l'étape suivante. La première règle non respectée lève son exception métier et arrête la chaîne
 * (fail-fast). Aucune étape ne connaît les autres : on en ajoute, retire ou réordonne une en ne changeant
 * que l'assemblage de la chaîne.
 * <p>
 * Pattern Template Method : {@link #valider(Object)} fixe le parcours de la chaîne, commun à toutes les
 * étapes ; chaque sous-classe ne fournit que sa règle, dans {@link #verifier(Object)}.
 * <p>
 * Une chaîne est assemblée une seule fois, par un validator du domaine (voir {@link ContratValidator}),
 * puis seulement parcourue. Les validators étant des instances uniques partagées entre les requêtes,
 * relier les étapes à chaque appel allongerait la chaîne sans fin : {@link #puis(EtapeValidation)} est
 * donc réservée au package {@code validation}, et les étapes n'ont pas d'autre état que leur suivante.
 *
 * @param <T> le type de l'objet validé
 */
public abstract class EtapeValidation<T> {
    private EtapeValidation<T> suivante;

    /**
     * Vérifie la règle propre à cette étape.
     *
     * @throws RuntimeException l'exception métier de la règle, si elle n'est pas respectée
     */
    protected abstract void verifier(T aValider);

    /**
     * Vérifie cette étape, puis toutes les suivantes, dans l'ordre de la chaîne.
     */
    public final void valider(T aValider) {
        Objects.requireNonNull(aValider, "L'objet à valider est obligatoire");
        verifier(aValider);
        if (suivante != null) {
            suivante.valider(aValider);
        }
    }

    /**
     * Ajoute une étape en fin de chaîne.
     *
     * @return la tête de chaîne, pour enchaîner les appels : {@code a.puis(b).puis(c)} donne a, b, c
     */
    final EtapeValidation<T> puis(EtapeValidation<T> etape) {
        Objects.requireNonNull(etape, "L'étape à ajouter est obligatoire");
        if (etape == this) {
            throw new IllegalArgumentException("Une étape ne peut pas être sa propre suivante");
        }
        if (suivante == null) {
            suivante = etape;
        } else {
            suivante.puis(etape);
        }
        return this;
    }
}
