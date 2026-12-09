package com.einvoice.invoice;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest(properties = "einvoice.app.name=invoice")
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
@Import(ResponseEnvelopeTest.EchoConfig.class)
class ResponseEnvelopeTest {

    private static final Pattern LOG_PROCESS_ID = Pattern.compile("\\[([0-9a-f-]{36})\\].*HTTP >> end GET /test/echo");

    @Autowired
    private MockMvcTester mvc;

    @Test
    void wrapsControllerBodyWithProcessIdFromLog(CapturedOutput output) {
        var body = mvc.get().uri("/test/echo").assertThat().hasStatusOk().bodyJson();

        body.extractingPath("$.statusCode").isEqualTo(200);
        body.extractingPath("$.message").isEqualTo("OK");
        body.extractingPath("$.data.text").isEqualTo("hi");

        Matcher logged = LOG_PROCESS_ID.matcher(output.getOut());
        assertThat(logged.find()).isTrue();
        body.extractingPath("$.processId").isEqualTo(logged.group(1));
    }

    record Echo(String text) {}

    @RestController
    static class EchoController {

        @GetMapping("/test/echo")
        Echo echo() {
            return new Echo("hi");
        }
    }

    @TestConfiguration
    static class EchoConfig {

        @Bean
        EchoController echoController() {
            return new EchoController();
        }
    }
}
