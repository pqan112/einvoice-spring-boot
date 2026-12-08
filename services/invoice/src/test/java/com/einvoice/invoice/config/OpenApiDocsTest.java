package com.einvoice.invoice.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest(properties = "einvoice.app.name=invoice")
@AutoConfigureMockMvc
class OpenApiDocsTest {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void servesOpenApiInfo() {
        mvc.get()
                .uri("/v3/api-docs")
                .assertThat()
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.info.title")
                .isEqualTo("eInvoice invoice API");
        mvc.get()
                .uri("/v3/api-docs")
                .assertThat()
                .bodyJson()
                .extractingPath("$.info.version")
                .isEqualTo("v1");
    }
}
