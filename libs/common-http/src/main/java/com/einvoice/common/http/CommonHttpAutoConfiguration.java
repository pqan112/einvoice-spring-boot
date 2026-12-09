package com.einvoice.common.http;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.support.RestClientHttpServiceGroupConfigurer;

@AutoConfiguration
public class CommonHttpAutoConfiguration {

    // Group configurer, not RestClientCustomizer: a customizer would also reach the gateway's RestClient.Builder
    // and make the proxy buffer request bodies.
    @Bean
    RestClientHttpServiceGroupConfigurer httpClientLoggingConfigurer() {
        var interceptor = new HttpClientLoggingInterceptor();
        return groups -> groups.forEachClient((group, builder) -> builder.requestInterceptor(interceptor));
    }
}
