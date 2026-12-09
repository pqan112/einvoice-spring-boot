package com.einvoice.invoice.api;

/** Invoice as sent over HTTP between bff and invoice (demo shape until commit 19). */
public record InvoiceDto(String id, String data) {}
