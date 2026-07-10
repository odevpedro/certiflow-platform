package com.certiflow.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.library.Architectures;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.*;
import static com.tngtech.archunit.library.Architectures.*;

@AnalyzeClasses(packages = "com.certiflow")
public class LayerDependencyTest {

    private static final String DOMAIN = "com.certiflow.domain";
    private static final String APPLICATION = "com.certiflow.application";
    private static final String INFRASTRUCTURE = "com.certiflow.infrastructure";
    private static final String API = "com.certiflow.api";

    private static JavaClasses allClasses;

    @BeforeAll
    static void setup() {
        allClasses = new ClassFileImporter().importPackages("com.certiflow");
    }

    @Test
    void shouldVerifyDomainDoesNotDependOnInfrastructureApplicationOrApi() {
        ArchRule rule = noClasses()
            .that().resideInAnyPackage(DOMAIN)
            .should().dependOnClassesThat()
            .resideInAnyPackage(APPLICATION, INFRASTRUCTURE, API);

        rule.check(allClasses);
    }

    @Test
    void shouldVerifyApplicationDependsOnDomainButNotOnInfrastructureOrApi() {
        ArchRule rule = noClasses()
            .that().resideInAnyPackage(APPLICATION)
            .should().dependOnClassesThat()
            .resideInAnyPackage(INFRASTRUCTURE, API);

        rule.check(allClasses);
    }

    @Test
    void shouldVerifyInfrastructureDependsOnDomainAndApplication() {
        ArchRule dependsOnDomain = classes()
            .that().resideInAnyPackage(INFRASTRUCTURE)
            .should().onlyDependOnClassesThat()
            .resideInAnyPackage(
                INFRASTRUCTURE,
                DOMAIN,
                APPLICATION,
                "java..",
                "com.amazonaws..",
                "org.slf4j..",
                "com.fasterxml.jackson..",
                "javax..",
                "jakarta.."
            );

        dependsOnDomain.check(allClasses);
    }

    @Test
    void shouldVerifyApiDependsOnApplicationAndDomain() {
        ArchRule rule = classes()
            .that().resideInAnyPackage(API)
            .should().onlyDependOnClassesThat()
            .resideInAnyPackage(
                API,
                APPLICATION,
                DOMAIN,
                "java..",
                "jakarta..",
                "javax..",
                "org.eclipse.microprofile..",
                "org.slf4j..",
                "com.fasterxml.jackson.."
            );

        rule.check(allClasses);
    }

    @Test
    void shouldHaveNoCyclicDependencies() {
        Architectures.LayeredArchitecture rule = layeredArchitecture()
            .consideringAllDependencies()

            .layer("Domain").definedBy(DOMAIN)
            .layer("Application").definedBy(APPLICATION)
            .layer("Infrastructure").definedBy(INFRASTRUCTURE)
            .layer("API").definedBy(API)

            .whereLayer("Domain").mayOnlyBeAccessedByLayers("Application", "Infrastructure", "API")
            .whereLayer("Application").mayOnlyBeAccessedByLayers("Infrastructure", "API")
            .whereLayer("Infrastructure").mayNotBeAccessedByAnyLayer()
            .whereLayer("API").mayNotBeAccessedByAnyLayer();

        rule.check(allClasses);
    }

    @Test
    void shouldVerifyDomainIsSelfContained() {
        ArchRule rule = classes()
            .that().resideInAPackage(DOMAIN)
            .should().onlyDependOnClassesThat()
            .resideInAnyPackage(
                DOMAIN,
                "java..",
                "org.slf4j..",
                "lombok.."
            );

        rule.check(allClasses);
    }

    @Test
    void shouldVerifyApplicationServicesOnlyCallDomainInterfaces() {
        ArchRule rule = classes()
            .that().resideInAPackage(APPLICATION + "..")
            .should().onlyAccessClassesThat()
            .resideInAnyPackage(
                APPLICATION,
                DOMAIN,
                "java..",
                "org.slf4j.."
            );

        rule.check(allClasses);
    }
}
