package com.ecommerce.common.observability;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.Filter;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;

class ObservabilityAutoConfigurationTest {

    @Test
    void loadsMdcTaskDecoratorWithoutServletApiOnClasspath() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(ObservabilityAutoConfiguration.class))
                .withClassLoader(new FilteredClassLoader(Filter.class))
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(MdcTaskDecorator.class);
                    assertThat(context).doesNotHaveBean(CorrelationIdFilter.class);
                });
    }

    @Test
    void registersCorrelationIdFilterInServletWebApplication() {
        new WebApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(ObservabilityAutoConfiguration.class))
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(MdcTaskDecorator.class);
                    assertThat(context).hasSingleBean(CorrelationIdFilter.class);
                });
    }
}
