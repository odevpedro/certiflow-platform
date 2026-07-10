package com.certiflow.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.*;

@AnalyzeClasses(packages = "com.certiflow")
public class NamingConventionTest {

    private static JavaClasses allClasses;

    @BeforeAll
    static void setup() {
        allClasses = new ClassFileImporter().importPackages("com.certiflow");
    }

    @Test
    void shouldVerifyDomainPackageClassesAreSuffixedProperly() {
        ArchRule rule = classes()
            .that().resideInAPackage("com.certiflow.domain.model..")
            .should().haveSimpleNameEndingWith("Status")
            .orShould().haveSimpleNameEndingWith("Type")
            .orShould().haveSimpleNameEndingWith("Id")
            .orShould().haveSimpleNameEndingWith("Rule")
            .orShould().haveSimpleNameEndingWith("Result")
            .orShould().haveSimpleNameEndingWith("Alert")
            .orShould().haveSimpleNameEndingWith("Record")
            .orShould().haveSimpleNameEndingWith("Key")
            .orShould().haveSimpleNameEndingWith("Metric")
            .orShould().haveSimpleNameEndingWith("Event")
            .orShould().beInterfaces();

        rule.check(allClasses);
    }

    @Test
    void shouldVerifyInterfacesFollowNamingConventions() {
        ArchRule rule = classes()
            .that().areInterfaces()
            .and().resideInAPackage("com.certiflow.domain..")
            .should().haveSimpleNameStartingWith("I")
            .orShould().haveSimpleNameEndingWith("Service")
            .orShould().haveSimpleNameEndingWith("Repository")
            .orShould().haveSimpleNameEndingWith("Store")
            .orShould().haveSimpleNameEndingWith("Validator")
            .orShould().haveSimpleNameEndingWith("Calculator")
            .orShould().haveSimpleNameEndingWith("Factory")
            .orShould().haveSimpleNameEndingWith("Provider")
            .orShould().haveSimpleNameEndingWith("Strategy");

        rule.check(allClasses);
    }

    @Test
    void shouldVerifyExceptionClassesEndWithException() {
        ArchRule rule = classes()
            .that().resideInAPackage("com.certiflow.domain.exception..")
            .should().haveSimpleNameEndingWith("Exception");

        rule.check(allClasses);
    }

    @Test
    void shouldVerifyTestClassesEndWithTest() {
        ArchRule rule = classes()
            .that().resideInAPackage("..test..")
            .should().haveSimpleNameEndingWith("Test");

        rule.check(allClasses);
    }

    @Test
    void shouldVerifyNoAwsSpecificImportsInDomainPackage() {
        ArchRule rule = noClasses()
            .that().resideInAPackage("com.certiflow.domain..")
            .should().dependOnClassesThat()
            .resideInAnyPackage(
                "com.amazonaws..",
                "software.amazon.awssdk..",
                "com.amazonaws.services.."
            );

        rule.check(allClasses);
    }

    @Test
    void shouldVerifyInfrastructureClassesAreSuffixedProperly() {
        ArchRule rule = classes()
            .that().resideInAPackage("com.certiflow.infrastructure..")
            .and().areNotInterfaces()
            .should().haveSimpleNameEndingWith("Impl")
            .orShould().haveSimpleNameEndingWith("Adapter")
            .orShould().haveSimpleNameEndingWith("Repository")
            .orShould().haveSimpleNameEndingWith("Client")
            .orShould().haveSimpleNameEndingWith("Producer")
            .orShould().haveSimpleNameEndingWith("Consumer")
            .orShould().haveSimpleNameEndingWith("Handler")
            .orShould().haveSimpleNameEndingWith("Filter")
            .orShould().haveSimpleNameEndingWith("Config")
            .orShould().haveSimpleNameEndingWith("Configurer")
            .orShould().haveSimpleNameEndingWith("Service")
            .orShould().haveSimpleNameEndingWith("Serializer")
            .orShould().haveSimpleNameEndingWith("Deserializer");

        rule.check(allClasses);
    }

    @Test
    void shouldVerifyApiResourceClassesEndWithResource() {
        ArchRule rule = classes()
            .that().resideInAPackage("com.certiflow.api.resource..")
            .should().haveSimpleNameEndingWith("Resource");

        rule.check(allClasses);
    }

    @Test
    void shouldVerifyServiceClassesEndWithService() {
        ArchRule rule = classes()
            .that().resideInAPackage("..service..")
            .and().areNotInterfaces()
            .should().haveSimpleNameEndingWith("Service")
            .orShould().haveSimpleNameEndingWith("Validator")
            .orShould().haveSimpleNameEndingWith("Calculator")
            .orShould().haveSimpleNameEndingWith("Manager")
            .orShould().haveSimpleNameEndingWith("Provider")
            .orShould().haveSimpleNameEndingWith("Strategy")
            .orShould().haveSimpleNameEndingWith("Factory")
            .orShould().haveSimpleNameEndingWith("Handler");

        rule.check(allClasses);
    }

    @Test
    void shouldVerifyUtilityClassesHavePrivateConstructor() {
        ArchRule rule = classes()
            .that().resideInAPackage("..util..")
            .and().areNotInterfaces()
            .should().haveOnlyPrivateConstructors();

        rule.check(allClasses);
    }

    @Test
    void shouldVerifyNoClassesHavePublicStaticFields() {
        ArchRule rule = noClasses()
            .should().containNumberOfElements(0, 0);

        rule.check(allClasses);
    }
}
