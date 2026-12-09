package com.einvoice.common.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.concurrent.TimeUnit;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Logs which controller method handled the request and how long it ran (DEBUG).
 * Runs after handler mapping, so it knows the controller method; the servlet filter does not.
 * Only controller methods are logged: gateway routes and static resources have no meaningful method name.
 */
public class HandlerLoggingInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(HandlerLoggingInterceptor.class);

    private static final String START_ATTRIBUTE = HandlerLoggingInterceptor.class.getName() + ".start";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        request.setAttribute(START_ATTRIBUTE, System.nanoTime());
        return true;
    }

    @Override
    public void afterCompletion(
            HttpServletRequest request, HttpServletResponse response, Object handler, @Nullable Exception ex) {
        if (handler instanceof HandlerMethod method && request.getAttribute(START_ATTRIBUTE) instanceof Long start) {
            log.debug(
                    "HANDLER >> {}#{} in {} ms",
                    method.getBeanType().getSimpleName(),
                    method.getMethod().getName(),
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start));
        }
    }
}
