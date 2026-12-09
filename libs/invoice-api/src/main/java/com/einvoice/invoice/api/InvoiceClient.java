package com.einvoice.invoice.api;

import com.einvoice.common.web.ResponseDto;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

/** HTTP contract of the invoice service; callers get a proxy of this interface. */
@HttpExchange("/invoices")
public interface InvoiceClient {

    @GetExchange("/{id}")
    ResponseDto<InvoiceDto> getInvoice(@PathVariable("id") String id);
}
