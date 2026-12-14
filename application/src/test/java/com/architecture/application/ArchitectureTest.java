package com.architecture.application;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

/**
 * Règles de dépendance de l'architecture hexagonale (APP-03).
 * <p>
 * La structure des modules Maven empêche déjà un adapter de voir un autre adapter. Ces règles
 * couvrent ce que Maven ne peut pas vérifier : le domaine reste sans framework, et les adapters
 * passent par les ports (jamais par les services ou validators concrets, pourtant présents dans
 * le même jar que les ports).
 */
@AnalyzeClasses(packages = "com.architecture", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {
    private static final String[] DOMAINE = {
            "com.architecture.model..", "com.architecture.event..", "com.architecture.exception..",
            "com.architecture.port..", "com.architecture.service..", "com.architecture.validation.."};
    private static final String[] ADAPTERS = {"com.architecture.adapter..", "com.architecture.rest.."};

    @ArchTest
    static final ArchRule domaineSansFramework = noClasses()
            .that().resideInAnyPackage(DOMAINE)
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.springframework..", "org.bson..", "com.mongodb..", "jakarta..", "com.fasterxml..")
            .because("le domaine ne dépend d'aucun framework technique");

    @ArchTest
    static final ArchRule domaineIgnoreAdaptersEtApplication = noClasses()
            .that().resideInAnyPackage(DOMAINE)
            .should().dependOnClassesThat().resideInAnyPackage(
                    "com.architecture.adapter..", "com.architecture.rest..", "com.architecture.application..")
            .because("les dépendances pointent vers le domaine, jamais l'inverse");

    @ArchTest
    static final ArchRule adaptersPassentParLesPorts = noClasses()
            .that().resideInAnyPackage(ADAPTERS)
            .should().dependOnClassesThat().resideInAnyPackage(
                    "com.architecture.service..", "com.architecture.validation..")
            .because("les adapters n'utilisent que les ports (in/out), le modèle, les événements et les exceptions");

    @ArchTest
    static final ArchRule adaptersIndependants = slices()
            .matching("com.architecture.adapter.(*)..")
            .should().notDependOnEachOther()
            .because("un adapter ne dépend jamais d'un autre adapter");

    @ArchTest
    static final ArchRule restIndependantDesAutresAdapters = noClasses()
            .that().resideInAPackage("com.architecture.rest..")
            .should().dependOnClassesThat().resideInAnyPackage("com.architecture.adapter..")
            .because("un adapter ne dépend jamais d'un autre adapter");

    @ArchTest
    static final ArchRule adaptersIgnorentApplication = noClasses()
            .that().resideInAnyPackage(ADAPTERS)
            .should().dependOnClassesThat().resideInAPackage("com.architecture.application..")
            .because("seule l'application assemble les modules");
}
