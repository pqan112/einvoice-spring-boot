package com.einvoice.invoice;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest(properties = "einvoice.app.name=invoice")
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class RequestLoggingTest {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void logsRequestEnd(CapturedOutput output) {
        mvc.get().uri("/v3/api-docs").assertThat().hasStatusOk();

        assertThat(output.getOut()).containsPattern("\\[[0-9a-f-]{36}\\].*HTTP >> end GET /v3/api-docs -> 200");
    }
}
