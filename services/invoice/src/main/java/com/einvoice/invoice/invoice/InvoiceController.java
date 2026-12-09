package com.einvoice.invoice.invoice;

import com.einvoice.invoice.api.InvoiceDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/invoices")
public class InvoiceController {

    @GetMapping("/{id}")
    public InvoiceDto getInvoice(@PathVariable String id) {
        return new InvoiceDto(id, "Invoice data: " + id);
    }
}
