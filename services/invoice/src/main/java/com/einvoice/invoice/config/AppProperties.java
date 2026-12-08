package com.einvoice.invoice.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Typed settings bound from the {@code einvoice.app} prefix.
 *
 * @param name application name, must not be blank
 */
@Validated
@ConfigurationProperties("einvoice.app")
public record AppProperties(@NotBlank String name) {}
