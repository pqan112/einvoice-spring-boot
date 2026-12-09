package com.einvoice.common.web;

/** Standard JSON envelope for every controller response. processId is null when no request is active. */
public record ResponseDto<T>(int statusCode, String message, String processId, T data) {}
