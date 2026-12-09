package com.einvoice.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.core.Ordered;

class CommonWebAutoConfigurationTest {

    private final AutoConfigurations configurations = AutoConfigurations.of(CommonWebAutoConfiguration.class);

    @Test
    void registersFilterInServletApp() {
        new WebApplicationContextRunner().withConfiguration(configurations).run(context -> {
            assertThat(context).hasSingleBean(FilterRegistrationBean.class);
            assertThat(context).hasSingleBean(ResponseDtoAdvice.class);
            assertThat(context.getBean(FilterRegistrationBean.class).getOrder())
                    .isEqualTo(Ordered.HIGHEST_PRECEDENCE + 10);
        });
    }

    @Test
    void skipsFilterInNonWebApp() {
        new ApplicationContextRunner().withConfiguration(configurations).run(context -> {
            assertThat(context).doesNotHaveBean(FilterRegistrationBean.class);
            assertThat(context).doesNotHaveBean(ResponseDtoAdvice.class);
        });
    }
}
