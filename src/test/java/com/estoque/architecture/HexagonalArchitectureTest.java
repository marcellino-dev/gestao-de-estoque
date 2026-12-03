package com.estoque.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class HexagonalArchitectureTest {

    private static JavaClasses projectClasses;

    @BeforeAll
    static void importProjectClasses() {
        projectClasses = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.estoque");
    }

    @Test
    void domainMustNotDependOnFrameworksOrAdapters() {
        noClasses()
                .that().resideInAPackage("com.estoque.domain..")
                .should().dependOnClassesThat().resideOutsideOfPackages(
                        "com.estoque.domain..",
                        "java.."
                )
                .check(projectClasses);
    }

    @Test
    void applicationMustNotDependOnAdaptersOrInfrastructure() {
        noClasses()
                .that().resideInAPackage("com.estoque.application..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.estoque.adapters..",
                        "com.estoque.infrastructure.."
                )
                .check(projectClasses);
    }

    @Test
    void inboundAdaptersMustNotDependOnOutboundAdapters() {
        noClasses()
                .that().resideInAPackage("com.estoque.adapters.in..")
                .should().dependOnClassesThat().resideInAPackage("com.estoque.adapters.out..")
                .check(projectClasses);
    }

    @Test
    void outboundAdaptersMustNotDependOnInboundAdapters() {
        noClasses()
                .that().resideInAPackage("com.estoque.adapters.out..")
                .should().dependOnClassesThat().resideInAPackage("com.estoque.adapters.in..")
                .check(projectClasses);
    }

    @Test
    void useCasesMustDependOnlyOnDomainAndApplicationPorts() {
        noClasses()
                .that().resideInAPackage("com.estoque.application.usecase..")
                .should().dependOnClassesThat().resideOutsideOfPackages(
                        "com.estoque.domain..",
                        "com.estoque.application.port..",
                        "java.."
                )
                .check(projectClasses);
    }
}
