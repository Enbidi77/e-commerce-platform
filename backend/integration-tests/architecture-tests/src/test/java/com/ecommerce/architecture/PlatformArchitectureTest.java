package com.ecommerce.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaClasses;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Enforces architectural invariants across all compiled shared libraries and microservices.
 */
class PlatformArchitectureTest {

    private static JavaClasses serviceClasses;
    private static JavaClasses sharedClasses;
    private static JavaClasses allPlatformClasses;

    @BeforeAll
    static void importCompiledPlatformClasses() {
        List<Path> serviceDirs = PlatformClassImporter.findCompiledModuleDirectories("services");
        List<Path> sharedDirs = PlatformClassImporter.findCompiledModuleDirectories("shared");
        List<Path> combined = new ArrayList<>(serviceDirs.size() + sharedDirs.size());
        combined.addAll(serviceDirs);
        combined.addAll(sharedDirs);

        serviceClasses = PlatformClassImporter.importPaths(serviceDirs);
        sharedClasses = PlatformClassImporter.importPaths(sharedDirs);
        allPlatformClasses = PlatformClassImporter.importPaths(combined);
    }

    @Test
    void compiledSharedAndServiceClassesArePresent() {
        assertThat(sharedClasses)
                .as("Compiled shared module classes must exist before architecture tests run")
                .isNotEmpty();
        assertThat(serviceClasses)
                .as("Compiled service classes must exist before architecture tests run")
                .isNotEmpty();
    }

    @Test
    void noFieldInjectionAllowed() {
        PlatformArchitectureRules.noFieldInjection().check(allPlatformClasses);
    }

    @Test
    void noStandardStreamsOrLegacyLoggingOrJodaTime() {
        PlatformArchitectureRules.noStandardStreams().check(allPlatformClasses);
        PlatformArchitectureRules.noJavaUtilLogging().check(allPlatformClasses);
        PlatformArchitectureRules.noJodaTime().check(allPlatformClasses);
    }

    @Test
    void noCrossServiceDependenciesAllowed() {
        for (String servicePackage : PlatformArchitectureRules.SERVICE_PACKAGES) {
            PlatformArchitectureRules.noCrossServiceDependencies(servicePackage).check(serviceClasses);
        }
    }

    @Test
    void sharedModulesStayPureTechnicalContracts() {
        PlatformArchitectureRules.sharedModulesMustNotDependOnJpa().check(sharedClasses);
        PlatformArchitectureRules.sharedModulesMustNotDependOnServices().check(sharedClasses);
    }

    @Test
    void featureSlicedLayerBoundariesAreRespected() {
        PlatformArchitectureRules.domainLayerMustNotDependOnWebOrInfrastructure().check(serviceClasses);
        PlatformArchitectureRules.applicationLayerMustNotDependOnApiOrServlet().check(serviceClasses);
        PlatformArchitectureRules.apiLayerMustNotDependOnInfrastructure().check(serviceClasses);
    }

    @Test
    void monetaryFieldsAndFinancialPackagesForbidFloatingPointTypes() {
        PlatformArchitectureRules.financialServicesMustNotUseFloatingPointInDomainOrApi().check(serviceClasses);
        PlatformArchitectureRules.monetaryFieldsMustNotUseFloatingPoint().check(allPlatformClasses);
        PlatformArchitectureRules.monetaryMethodsMustNotReturnOrAcceptFloatingPoint().check(allPlatformClasses);
    }

    @Test
    void securityHygieneRulesAreEnforced() {
        PlatformArchitectureRules.noWildcardCrossOriginOnClasses().check(allPlatformClasses);
        PlatformArchitectureRules.noWildcardCrossOriginOnMethods().check(allPlatformClasses);
        PlatformArchitectureRules.restControllersMustResideInApiPackage().check(serviceClasses);
        PlatformArchitectureRules.securityConfigurationsMustResideInConfigurationOrInfrastructure().check(serviceClasses);
        PlatformArchitectureRules.domainLayerMustNotDependOnSpringSecurity().check(serviceClasses);
    }
}
