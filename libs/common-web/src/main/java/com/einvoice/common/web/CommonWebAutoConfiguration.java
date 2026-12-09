package com.einvoice.common.web;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;

@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class CommonWebAutoConfiguration {

    @Bean
    FilterRegistrationBean<ProcessIdLoggingFilter> processIdLoggingFilter() {
        var registration = new FilterRegistrationBean<>(new ProcessIdLoggingFilter());
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        return registration;
    }

    @Bean
    ResponseDtoAdvice responseDtoAdvice() {
        return new ResponseDtoAdvice();
    }
}
