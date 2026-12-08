package com.einvoice.invoice.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest(properties = "einvoice.app.name=invoice")
@AutoConfigureMockMvc
@ActiveProfiles("prod")
class OpenApiDocsDisabledInProdTest {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void hidesOpenApiDocs() {
        mvc.get().uri("/v3/api-docs").assertThat().hasStatus(404);
    }
}
