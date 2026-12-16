package com.architecture.rest.common;

import com.architecture.exception.ChevauchementLocationException;
import com.architecture.exception.ClientAvecContratsActifsException;
import com.architecture.exception.ClientDejaExistantException;
import com.architecture.exception.ClientMineurException;
import com.architecture.exception.ContratNonModifiableException;
import com.architecture.exception.ExceptionMetier;
import com.architecture.exception.PermisDejaUtiliseException;
import com.architecture.exception.RessourceIntrouvableException;
import com.architecture.exception.VehiculeAvecContratsActifsException;
import com.architecture.exception.VehiculeDejaEnLocationException;
import com.architecture.exception.VehiculeDejaExistantException;
import com.architecture.exception.VehiculeEnLocationException;
import com.architecture.exception.VehiculeEnPanneException;
import com.architecture.exception.VehiculePasEnLocationException;
import com.architecture.model.Immatriculation;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AssignableTypeFilter;
import org.springframework.http.HttpStatus;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class RestExceptionHandlerTest {

    /**
     * Statut HTTP attendu pour chaque exception métier. Toute nouvelle exception du domaine
     * fait échouer {@link #chaqueExceptionMetierAUnStatutDecide()} tant qu'elle n'est pas ajoutée ici :
     * son statut HTTP doit être un choix explicite, pas le statut par défaut.
     */
    private static final Map<Class<? extends ExceptionMetier>, HttpStatus> STATUTS_ATTENDUS = Map.ofEntries(
            Map.entry(RessourceIntrouvableException.class, HttpStatus.NOT_FOUND),
            Map.entry(ClientDejaExistantException.class, HttpStatus.CONFLICT),
            Map.entry(PermisDejaUtiliseException.class, HttpStatus.CONFLICT),
            Map.entry(VehiculeDejaExistantException.class, HttpStatus.CONFLICT),
            Map.entry(ChevauchementLocationException.class, HttpStatus.CONFLICT),
            Map.entry(ClientAvecContratsActifsException.class, HttpStatus.CONFLICT),
            Map.entry(VehiculeAvecContratsActifsException.class, HttpStatus.CONFLICT),
            Map.entry(ContratNonModifiableException.class, HttpStatus.UNPROCESSABLE_ENTITY),
            Map.entry(ClientMineurException.class, HttpStatus.UNPROCESSABLE_ENTITY),
            Map.entry(VehiculeEnPanneException.class, HttpStatus.UNPROCESSABLE_ENTITY),
            Map.entry(VehiculeDejaEnLocationException.class, HttpStatus.UNPROCESSABLE_ENTITY),
            Map.entry(VehiculeEnLocationException.class, HttpStatus.UNPROCESSABLE_ENTITY),
            Map.entry(VehiculePasEnLocationException.class, HttpStatus.UNPROCESSABLE_ENTITY));

    @Test
    void chaqueExceptionMetierAUnStatutDecide() {
        assertThat(exceptionsMetierDuDomaine()).containsExactlyInAnyOrderElementsOf(STATUTS_ATTENDUS.keySet());
    }

    @Test
    void chaqueExceptionMetierEstTraduiteDansLeStatutAttendu() throws ReflectiveOperationException {
        for (var attendu : STATUTS_ATTENDUS.entrySet()) {
            ExceptionMetier exception = attendu.getKey().getConstructor(String.class).newInstance("message");
            assertThat(RestExceptionHandler.statusOf(exception))
                    .as(attendu.getKey().getSimpleName())
                    .isEqualTo(attendu.getValue());
        }
    }

    @Test
    void illegalArgumentLeveeParLeDomaine_vientDuDomaine() {
        IllegalArgumentException exception =
                catchThrowableOfType(IllegalArgumentException.class, () -> new Immatriculation("invalide"));

        assertThat(RestExceptionHandler.vientDuDomaine(exception)).isTrue();
    }

    @Test
    void illegalArgumentLeveeParLeJdkPourLeDomaine_vientDuDomaine() {
        assertThatThrownBy(() -> com.architecture.model.ClientId.fromString("pas-un-uuid"))
                .isInstanceOf(IllegalArgumentException.class)
                .satisfies(exception -> assertThat(RestExceptionHandler.vientDuDomaine(exception)).isTrue());
    }

    @Test
    void illegalArgumentLeveeHorsDuDomaine_neVientPasDuDomaine() {
        // Levée ici, dans le package de l'adapter REST : même cas qu'une erreur d'un adapter de persistance.
        assertThat(RestExceptionHandler.vientDuDomaine(new IllegalArgumentException("adapter"))).isFalse();
    }

    @Test
    void illegalArgumentSansPileDAppel_neVientPasDuDomaine() {
        IllegalArgumentException sansPile = new IllegalArgumentException("pile vidée");
        sansPile.setStackTrace(new StackTraceElement[0]);

        assertThat(RestExceptionHandler.vientDuDomaine(sansPile)).isFalse();
    }

    @SuppressWarnings("unchecked")
    private static Set<Class<? extends ExceptionMetier>> exceptionsMetierDuDomaine() {
        var scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AssignableTypeFilter(ExceptionMetier.class));
        return scanner.findCandidateComponents(ExceptionMetier.class.getPackageName()).stream()
                .map(BeanDefinition::getBeanClassName)
                .map(nom -> {
                    try {
                        return (Class<? extends ExceptionMetier>) Class.forName(nom);
                    } catch (ClassNotFoundException e) {
                        throw new IllegalStateException(e);
                    }
                })
                .collect(Collectors.toSet());
    }
}
