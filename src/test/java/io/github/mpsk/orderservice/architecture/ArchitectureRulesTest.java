package io.github.mpsk.orderservice.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

class ArchitectureRulesTest {

    private static final String BASE_PACKAGE = "io.github.mpsk.orderservice";

    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .importPackages(BASE_PACKAGE);

    @Test
    void domainLayerShouldNotDependOnSpringOrInfrastructure() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("..domain..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("org.springframework..", "..infrastructure..")
                .because("Domain layer must be pure and not depend on Spring or infrastructure frameworks");

        rule.check(CLASSES);
    }

    @Test
    void applicationLayerShouldNotDependOnInfrastructure() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("..application..")
                .should().dependOnClassesThat()
                .resideInAPackage("..infrastructure..")
                .because("Application layer must not depend on infrastructure implementations");

        rule.check(CLASSES);
    }

    @Test
    void domainLayerShouldOnlyBeAccessedByApplicationAndInfrastructure() {
        ArchRule rule = layeredArchitecture()
                .consideringAllDependencies()
                .layer("Domain").definedBy("..domain..")
                .layer("Application").definedBy("..application..")
                .layer("Infrastructure").definedBy("..infrastructure..")
                .whereLayer("Domain").mayOnlyBeAccessedByLayers("Application", "Infrastructure", "Domain")
                .whereLayer("Application").mayOnlyBeAccessedByLayers("Infrastructure", "Application")
                .whereLayer("Infrastructure").mayNotBeAccessedByAnyLayer()
                .because("Standard hexagonal architecture access flow: Infra -> Application -> Domain, with Infra accessing Domain for persistence mappings");

        rule.check(CLASSES);
    }

    @Test
    void noClassesShouldDependOnSpringInDomain() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("..domain..")
                .should().dependOnClassesThat()
                .areAnnotatedWith(org.springframework.stereotype.Component.class)
                .orShould().dependOnClassesThat()
                .areAnnotatedWith(org.springframework.stereotype.Service.class)
                .orShould().dependOnClassesThat()
                .areAnnotatedWith(org.springframework.stereotype.Repository.class)
                .orShould().dependOnClassesThat()
                .areAnnotatedWith(org.springframework.web.bind.annotation.RestController.class)
                .because("Domain must not depend on Spring stereotypes or web annotations");

        rule.check(CLASSES);
    }

    @Test
    void infrastructureInboundAdaptersShouldUseApplicationUseCases() {
        ArchRule rule = classes()
                .that().resideInAPackage("..infrastructure.adapter.in.web..")
                .and().haveSimpleNameEndingWith("Controller")
                .should().dependOnClassesThat()
                .resideInAnyPackage("..application.port.in..", "..application.model..", "org.springframework..", "java..")
                .because("Inbound web adapters should depend on application ports or models");

        rule.check(CLASSES);
    }

    @Test
    void persistenceClassesShouldOnlyBeInInfrastructure() {
        ArchRule rule = classes()
                .that().haveSimpleNameEndingWith("RowMapper")
                .or().haveSimpleNameEndingWith("Converter")
                .should().resideInAPackage("..infrastructure..")
                .because("Persistence implementation classes (RowMapper, Converter) must be in infrastructure layer");

        rule.check(CLASSES);
    }

    @Test
    void domainExceptionsShouldNotDependOnSpring() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("..domain.exception..")
                .should().dependOnClassesThat()
                .resideInAPackage("org.springframework..")
                .because("Domain exceptions must not depend on Spring");

        rule.check(CLASSES);
    }

    @Test
    void applicationExceptionsShouldNotDependOnInfrastructure() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("..application.exception..")
                .should().dependOnClassesThat()
                .resideInAPackage("..infrastructure..")
                .because("Application exceptions must not depend on infrastructure");

        rule.check(CLASSES);
    }

    @Test
    void configClassesShouldOnlyBeInInfrastructure() {
        ArchRule rule = classes()
                .that().areAnnotatedWith(org.springframework.context.annotation.Configuration.class)
                .should().resideInAPackage("..infrastructure.config..")
                .because("Spring @Configuration classes must be in infrastructure.config package");

        rule.check(CLASSES);
    }

    @Test
    void webControllersShouldOnlyBeInInfrastructureInbound() {
        ArchRule rule = classes()
                .that().areAnnotatedWith(org.springframework.web.bind.annotation.RestController.class)
                .or().areAnnotatedWith(org.springframework.stereotype.Controller.class)
                .should().resideInAPackage("..infrastructure.adapter.in.web..")
                .because("Spring MVC Controllers must be in infrastructure.adapter.in.web package");

        rule.check(CLASSES);
    }
}