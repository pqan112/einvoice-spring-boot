package com.einvoice.common.web;

import org.jspecify.annotations.Nullable;
import org.slf4j.MDC;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/**
 * Wraps every JSON controller body in a {@link ResponseDto}.
 * Skipped: bodies written by non-JSON converters (String, byte[] such as springdoc), bodies that are
 * already a ResponseDto, and ProblemDetail (errors are built by {@link GlobalExceptionHandler}).
 */
// Object is the real type here: the advice sees any controller return type.
@RestControllerAdvice(basePackages = "com.einvoice")
public class ResponseDtoAdvice implements ResponseBodyAdvice<Object> {

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return JacksonJsonHttpMessageConverter.class.isAssignableFrom(converterType);
    }

    @Override
    public @Nullable Object beforeBodyWrite(
            @Nullable Object body,
            MethodParameter returnType,
            MediaType selectedContentType,
            Class<? extends HttpMessageConverter<?>> selectedConverterType,
            ServerHttpRequest request,
            ServerHttpResponse response) {
        if (body instanceof ResponseDto || body instanceof ProblemDetail) {
            return body;
        }
        int status = response instanceof ServletServerHttpResponse servletResponse
                ? servletResponse.getServletResponse().getStatus()
                : HttpStatus.OK.value();
        HttpStatus resolved = HttpStatus.resolve(status);
        String message = resolved != null ? resolved.name() : String.valueOf(status);
        return new ResponseDto<>(status, message, MDC.get(ProcessIdLoggingFilter.MDC_KEY), body);
    }
}
