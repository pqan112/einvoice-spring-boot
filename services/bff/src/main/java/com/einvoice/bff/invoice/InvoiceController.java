package com.einvoice.bff.invoice;

import com.einvoice.invoice.api.InvoiceClient;
import com.einvoice.invoice.api.InvoiceDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/invoices")
public class InvoiceController {

    private final InvoiceClient invoiceClient;

    public InvoiceController(InvoiceClient invoiceClient) {
        this.invoiceClient = invoiceClient;
    }

    @GetMapping("/{id}")
    public InvoiceDto getInvoice(@PathVariable String id) {
        return invoiceClient.getInvoice(id).data();
    }
}
