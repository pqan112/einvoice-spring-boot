package com.einvoice.common.http;

import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

/**
 * Logs method, URL, status and duration of every call made by an {@code @HttpExchange} client.
 * Applied to HTTP service groups only, so gateway proxy traffic is not logged. Never logs body or headers.
 */
public class HttpClientLoggingInterceptor implements ClientHttpRequestInterceptor {

    private static final Logger log = LoggerFactory.getLogger(HttpClientLoggingInterceptor.class);

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        long start = System.nanoTime();
        try {
            ClientHttpResponse response = execution.execute(request, body);
            log.debug(
                    "HTTP CLIENT >> {} {} -> {} in {} ms",
                    request.getMethod(),
                    request.getURI(),
                    response.getStatusCode().value(),
                    elapsedMillis(start));
            return response;
        } catch (IOException ex) {
            log.warn(
                    "HTTP CLIENT >> {} {} failed in {} ms: {}",
                    request.getMethod(),
                    request.getURI(),
                    elapsedMillis(start),
                    ex.toString());
            throw ex;
        }
    }

    private static long elapsedMillis(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }
}
