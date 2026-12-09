package com.einvoice.bff.invoice;

import com.einvoice.invoice.api.InvoiceClient;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.service.registry.ImportHttpServices;

/** Group "invoice" gets its base URL from {@code spring.http.serviceclient.invoice.*}. */
@Configuration(proxyBeanMethods = false)
@ImportHttpServices(group = "invoice", types = InvoiceClient.class)
public class InvoiceClientConfig {}
