package com.einvoice.invoice.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
class ForwardedServerUrlTest {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void usesForwardedHeadersInServerUrl() {
        mvc.get()
                .uri("/v3/api-docs")
                .header("X-Forwarded-Host", "localhost:8080")
                .header("X-Forwarded-Proto", "http")
                .header("X-Forwarded-Prefix", "/api/invoice")
                .assertThat()
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.servers[0].url")
                .isEqualTo("http://localhost:8080/api/invoice");
    }
}
