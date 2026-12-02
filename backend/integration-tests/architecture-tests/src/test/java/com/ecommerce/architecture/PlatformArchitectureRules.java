package com.ecommerce.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_USE_JAVA_UTIL_LOGGING;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_USE_JODATIME;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.properties.HasAnnotations;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RestController;

/**
 * Reusable ArchUnit rule definitions shared by the live platform verification suite
 * and the self-test fixture suite.
 */
final class PlatformArchitectureRules {

    static final List<String> SERVICE_PACKAGES = List.of(
            "gateway",
            "customer",
            "catalog",
            "inventory",
            "cart",
            "pricing",
            "promotion",
            "order",
            "payment",
            "shipping",
            "notification",
            "review",
            "search",
            "admin");

    private static final String MONETARY_NAME_REGEX =
            "(?i).*(price|amount|total|subtotal|tax|discount|fee|refund|balance|money|cost|credit|debit).*";

    private static final Set<String> FLOATING_POINT_TYPES = Set.of(
            "float",
            "double",
            Float.class.getName(),
            Double.class.getName());

    private PlatformArchitectureRules() {
    }

    static ArchRule noFieldInjection() {
        return NO_CLASSES_SHOULD_USE_FIELD_INJECTION
                .because("Constructor injection is required across all services and shared modules.");
    }

    static ArchRule noStandardStreams() {
        return NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS
                .because("Services must use SLF4J structured logging instead of System.out/System.err.");
    }

    static ArchRule noJavaUtilLogging() {
        return NO_CLASSES_SHOULD_USE_JAVA_UTIL_LOGGING
                .because("Services must log through SLF4J/Logback.");
    }

    static ArchRule noJodaTime() {
        return NO_CLASSES_SHOULD_USE_JODATIME
                .because("Use java.time.* instead of Joda-Time.");
    }

    static ArchRule noCrossServiceDependencies(String ownerServicePackage) {
        String[] forbiddenOtherServices = SERVICE_PACKAGES.stream()
                .filter(pkg -> !pkg.equals(ownerServicePackage))
                .map(pkg -> "com.ecommerce." + pkg + "..")
                .toArray(String[]::new);

        return noClasses()
                .that().resideInAPackage("com.ecommerce." + ownerServicePackage + "..")
                .should().dependOnClassesThat().resideInAnyPackage(forbiddenOtherServices)
                .allowEmptyShould(true)
                .because("Service '" + ownerServicePackage + "' must never import classes from other bounded-context services.");
    }

    static ArchRule sharedModulesMustNotDependOnJpa() {
        return noClasses()
                .that().resideInAPackage("com.ecommerce.common..")
                .should().dependOnClassesThat().resideInAnyPackage("jakarta.persistence..")
                .allowEmptyShould(true)
                .because("Shared modules must remain pure technical contracts with no JPA entities.");
    }

    static ArchRule sharedModulesMustNotDependOnServices() {
        String[] servicePackages = SERVICE_PACKAGES.stream()
                .map(pkg -> "com.ecommerce." + pkg + "..")
                .toArray(String[]::new);

        return noClasses()
                .that().resideInAPackage("com.ecommerce.common..")
                .should().dependOnClassesThat().resideInAnyPackage(servicePackages)
                .allowEmptyShould(true)
                .because("Shared modules must never depend on bounded-context services.");
    }

    static ArchRule domainLayerMustNotDependOnWebOrInfrastructure() {
        return noClasses()
                .that().resideInAPackage("..domain..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "..api..",
                        "..infrastructure..",
                        "org.springframework.web..",
                        "jakarta.servlet..")
                .allowEmptyShould(true)
                .because("Domain packages must stay decoupled from transport/API and infrastructure adapters.");
    }

    static ArchRule applicationLayerMustNotDependOnApiOrServlet() {
        return noClasses()
                .that().resideInAPackage("..application..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "..api..",
                        "jakarta.servlet..")
                .allowEmptyShould(true)
                .because("Application layer must not depend on HTTP controllers or Servlet APIs.");
    }

    static ArchRule apiLayerMustNotDependOnInfrastructure() {
        return noClasses()
                .that().resideInAPackage("..api..")
                .should().dependOnClassesThat().resideInAPackage("..infrastructure..")
                .allowEmptyShould(true)
                .because("API controllers must delegate through application services rather than calling infrastructure adapters directly.");
    }

    static ArchRule financialServicesMustNotUseFloatingPointInDomainOrApi() {
        return noClasses()
                .that().resideInAnyPackage(
                        "com.ecommerce.pricing..domain..",
                        "com.ecommerce.pricing..api..",
                        "com.ecommerce.promotion..domain..",
                        "com.ecommerce.promotion..api..",
                        "com.ecommerce.order..domain..",
                        "com.ecommerce.order..api..",
                        "com.ecommerce.payment..domain..",
                        "com.ecommerce.payment..api..",
                        "com.ecommerce.cart..domain..",
                        "com.ecommerce.cart..api..")
                .should().dependOnClassesThat().haveNameMatching("java\\.lang\\.(Float|Double)")
                .allowEmptyShould(true)
                .because("Monetary and pricing domain/API packages must use BigDecimal instead of Float or Double.");
    }

    static ArchRule monetaryFieldsMustNotUseFloatingPoint() {
        return fields()
                .that().haveNameMatching(MONETARY_NAME_REGEX)
                .should().notHaveRawType(Float.class)
                .andShould().notHaveRawType(Double.class)
                .andShould().notHaveRawType(float.class)
                .andShould().notHaveRawType(double.class)
                .allowEmptyShould(true)
                .because("Monetary fields must use BigDecimal, never float/double/Float/Double.");
    }

    static ArchRule monetaryMethodsMustNotReturnOrAcceptFloatingPoint() {
        return methods()
                .that().haveNameMatching(MONETARY_NAME_REGEX)
                .should(notUseFloatingPointInSignature())
                .allowEmptyShould(true)
                .because("Monetary APIs and domain methods must use BigDecimal, never float/double/Float/Double.");
    }

    static ArchRule noWildcardCrossOriginOnClasses() {
        return classes()
                .that().areAnnotatedWith(CrossOrigin.class)
                .should(notDeclareWildcardCrossOrigin())
                .allowEmptyShould(true)
                .because("Wildcard @CrossOrigin(origins=\"*\") is forbidden; configure explicit CORS origins at api-gateway.");
    }

    static ArchRule noWildcardCrossOriginOnMethods() {
        return methods()
                .that().areAnnotatedWith(CrossOrigin.class)
                .should(notDeclareWildcardCrossOrigin())
                .allowEmptyShould(true)
                .because("Wildcard @CrossOrigin(origins=\"*\") is forbidden; configure explicit CORS origins at api-gateway.");
    }

    static ArchRule restControllersMustResideInApiPackage() {
        return classes()
                .that().areAnnotatedWith(RestController.class)
                .should().resideInAPackage("..api..")
                .allowEmptyShould(true)
                .because("REST controllers must reside in ..api.. packages.");
    }

    static ArchRule securityConfigurationsMustResideInConfigurationOrInfrastructure() {
        return classes()
                .that().areAnnotatedWith(EnableWebSecurity.class)
                .or().areAnnotatedWith(EnableMethodSecurity.class)
                .or().areAnnotatedWith("org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity")
                .or().areAnnotatedWith("org.springframework.security.config.annotation.method.configuration.EnableReactiveMethodSecurity")
                .should().resideInAnyPackage("..configuration..", "..infrastructure..")
                .allowEmptyShould(true)
                .because("Security configuration classes must live in ..configuration.. or ..infrastructure.. packages.");
    }

    static ArchRule domainLayerMustNotDependOnSpringSecurity() {
        return noClasses()
                .that().resideInAPackage("..domain..")
                .should().dependOnClassesThat().resideInAPackage("org.springframework.security..")
                .allowEmptyShould(true)
                .because("Domain models must stay decoupled from Spring Security framework types.");
    }

    private static <T extends HasAnnotations<T>> ArchCondition<T> notDeclareWildcardCrossOrigin() {
        return new ArchCondition<>("not declare wildcard '*' origins on @CrossOrigin") {
            @Override
            public void check(T item, ConditionEvents events) {
                if (!item.isAnnotatedWith(CrossOrigin.class)) {
                    return;
                }
                CrossOrigin crossOrigin = item.getAnnotationOfType(CrossOrigin.class);
                String[] origins = crossOrigin.origins();
                String[] value = crossOrigin.value();
                boolean hasWildcard = containsWildcard(origins)
                        || containsWildcard(value)
                        || (origins.length == 0 && value.length == 0);
                if (hasWildcard) {
                    events.add(SimpleConditionEvent.violated(
                            item,
                            item.toString() + " uses @CrossOrigin with default/wildcard '*' origin"));
                }
            }
        };
    }

    private static boolean containsWildcard(String[] values) {
        return values != null && Arrays.stream(values).anyMatch(s -> "*".equals(s.trim()));
    }

    private static ArchCondition<JavaMethod> notUseFloatingPointInSignature() {
        return new ArchCondition<>("not use float/double/Float/Double in return type or parameters") {
            @Override
            public void check(JavaMethod method, ConditionEvents events) {
                String returnTypeName = method.getRawReturnType().getName();
                if (FLOATING_POINT_TYPES.contains(returnTypeName)) {
                    events.add(SimpleConditionEvent.violated(
                            method,
                            method.getFullName() + " returns floating-point type " + returnTypeName));
                }
                for (JavaClass paramType : method.getRawParameterTypes()) {
                    if (FLOATING_POINT_TYPES.contains(paramType.getName())) {
                        events.add(SimpleConditionEvent.violated(
                                method,
                                method.getFullName() + " accepts floating-point parameter " + paramType.getName()));
                    }
                }
            }
        };
    }
}
