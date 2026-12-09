package com.einvoice.common.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Gives every request a fresh processId in the MDC and logs request start and end.
 * An incoming X-Process-Id header is ignored on purpose (propagation comes later).
 */
public class ProcessIdLoggingFilter extends OncePerRequestFilter {

    public static final String MDC_KEY = "processId";

    private static final Logger log = LoggerFactory.getLogger(ProcessIdLoggingFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long startNanos = System.nanoTime();
        MDC.put(MDC_KEY, UUID.randomUUID().toString());
        String method = request.getMethod();
        String uri = request.getRequestURI();
        log.debug("HTTP >> start {} {}", method, uri);
        try {
            chain.doFilter(request, response);
            log.info("HTTP >> end {} {} -> {} in {} ms", method, uri, response.getStatus(), elapsedMillis(startNanos));
        } catch (IOException | ServletException | RuntimeException e) {
            log.error(
                    "HTTP >> failed {} {} {} in {} ms",
                    method,
                    uri,
                    e.getClass().getSimpleName(),
                    elapsedMillis(startNanos));
            throw e;
        } finally {
            MDC.remove(MDC_KEY);
        }
    }

    private static long elapsedMillis(long startNanos) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
    }
}
