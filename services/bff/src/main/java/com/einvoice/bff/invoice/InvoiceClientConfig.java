package com.einvoice.bff.invoice;

import com.einvoice.invoice.api.InvoiceClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
public class InvoiceClientConfig {

    @Bean
    InvoiceClient invoiceClient(RestClient.Builder builder, InvoiceClientProperties properties) {
        RestClient restClient = builder.baseUrl(properties.baseUrl().toString()).build();
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient))
                .build()
                .createClient(InvoiceClient.class);
    }
}
