package com.ecommerce.architecture;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Proves that our ArchUnit rules catch real violations using synthetic fixtures.
 */
class ArchUnitRulesSelfTest {

    @Test
    void monetaryFloatingPointRuleRejectsDoublePriceAndAcceptsBigDecimalPrice() {
        JavaClasses bad = new ClassFileImporter().importClasses(BadMonetaryFixture.class);
        JavaClasses good = new ClassFileImporter().importClasses(GoodMonetaryFixture.class);

        PlatformArchitectureRules.monetaryFieldsMustNotUseFloatingPoint().check(good);
        PlatformArchitectureRules.monetaryMethodsMustNotReturnOrAcceptFloatingPoint().check(good);

        assertThatThrownBy(() -> PlatformArchitectureRules.monetaryFieldsMustNotUseFloatingPoint().check(bad))
                .isInstanceOf(AssertionError.class);
        assertThatThrownBy(() -> PlatformArchitectureRules.monetaryMethodsMustNotReturnOrAcceptFloatingPoint().check(bad))
                .isInstanceOf(AssertionError.class);
    }

    @Test
    void fieldInjectionRuleRejectsAutowiredFieldAndAcceptsConstructorInjection() {
        JavaClasses bad = new ClassFileImporter().importClasses(BadFieldInjectionFixture.class);
        JavaClasses good = new ClassFileImporter().importClasses(GoodConstructorInjectionFixture.class);

        PlatformArchitectureRules.noFieldInjection().check(good);

        assertThatThrownBy(() -> PlatformArchitectureRules.noFieldInjection().check(bad))
                .isInstanceOf(AssertionError.class);
    }

    static class BadMonetaryFixture {
        private double totalPrice;

        Double calculateTotalAmount(Double unitPrice) {
            return totalPrice + unitPrice;
        }
    }

    static class GoodMonetaryFixture {
        private final BigDecimal totalPrice = BigDecimal.ZERO;

        BigDecimal calculateTotalAmount(BigDecimal unitPrice) {
            return totalPrice.add(unitPrice);
        }
    }

    static class BadFieldInjectionFixture {
        @Autowired
        private String injectedDependency;

        String getInjectedDependency() {
            return injectedDependency;
        }
    }

    static class GoodConstructorInjectionFixture {
        private final String dependency;

        GoodConstructorInjectionFixture(String dependency) {
            this.dependency = dependency;
        }

        String getDependency() {
            return dependency;
        }
    }
}
