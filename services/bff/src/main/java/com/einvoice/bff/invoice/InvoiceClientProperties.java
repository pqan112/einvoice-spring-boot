package com.einvoice.bff.invoice;

import jakarta.validation.constraints.NotNull;
import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Typed settings bound from the {@code einvoice.clients.invoice} prefix.
 *
 * @param baseUrl root URL of the invoice service
 */
@Validated
@ConfigurationProperties("einvoice.clients.invoice")
public record InvoiceClientProperties(@NotNull URI baseUrl) {}
