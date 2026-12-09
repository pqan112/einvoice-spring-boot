package com.einvoice.bff.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
class SwaggerUrlsTest {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void listsBffAndInvoiceSpecs() {
        var swaggerConfig = mvc.get().uri("/v3/api-docs/swagger-config").assertThat();

        swaggerConfig.hasStatusOk().bodyJson().extractingPath("$.urls[0].name").isEqualTo("bff");
        swaggerConfig.bodyJson().extractingPath("$.urls[1].name").isEqualTo("invoice");
        swaggerConfig.bodyJson().extractingPath("$.urls[1].url").isEqualTo("/api/invoice/v3/api-docs");
        swaggerConfig.bodyJson().extractingPath("$['urls.primaryName']").isEqualTo("bff");
    }

    @Test
    void keepsGatewayRoutesOutOfBffSpec() {
        mvc.get().uri("/v3/api-docs").assertThat().hasStatusOk().bodyText().doesNotContain("/invoice");
    }
}
