package com.einvoice.invoice.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.bind.validation.BindValidationException;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.validation.autoconfigure.ValidationAutoConfiguration;
import org.springframework.context.annotation.Configuration;

class AppPropertiesTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ValidationAutoConfiguration.class))
            .withUserConfiguration(TestConfig.class);

    @Test
    void bindsNameWhenPresent() {
        contextRunner.withPropertyValues("einvoice.app.name=invoice").run(context -> {
            assertThat(context).hasSingleBean(AppProperties.class);
            assertThat(context.getBean(AppProperties.class).name()).isEqualTo("invoice");
        });
    }

    @Test
    void failsWhenNameMissing() {
        contextRunner.run(context ->
                assertThat(context.getStartupFailure()).hasRootCauseInstanceOf(BindValidationException.class));
    }

    @Test
    void failsWhenNameBlank() {
        contextRunner
                .withPropertyValues("einvoice.app.name=  ")
                .run(context ->
                        assertThat(context.getStartupFailure()).hasRootCauseInstanceOf(BindValidationException.class));
    }

    @Configuration
    @EnableConfigurationProperties(AppProperties.class)
    static class TestConfig {}
}
