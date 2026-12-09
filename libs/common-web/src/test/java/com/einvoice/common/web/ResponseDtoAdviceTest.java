package com.einvoice.common.web;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

class ResponseDtoAdviceTest {

    private final MockMvcTester mvc = MockMvcTester.create(MockMvcBuilders.standaloneSetup(new TestController())
            .setControllerAdvice(new ResponseDtoAdvice())
            .setMessageConverters(new StringHttpMessageConverter(), new JacksonJsonHttpMessageConverter())
            .addFilters(new ProcessIdLoggingFilter())
            .build());

    @Test
    void wrapsRecordBody() {
        mvc.get()
                .uri("/record")
                .assertThat()
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.statusCode")
                .isEqualTo(200);
        mvc.get()
                .uri("/record")
                .assertThat()
                .bodyJson()
                .extractingPath("$.message")
                .isEqualTo("OK");
        mvc.get()
                .uri("/record")
                .assertThat()
                .bodyJson()
                .extractingPath("$.data.name")
                .isEqualTo("abc");
        mvc.get()
                .uri("/record")
                .assertThat()
                .bodyJson()
                .extractingPath("$.processId")
                .asString()
                .hasSize(36);
    }

    @Test
    void usesResponseEntityStatus() {
        mvc.get()
                .uri("/created")
                .assertThat()
                .bodyJson()
                .extractingPath("$.statusCode")
                .isEqualTo(201);
        mvc.get()
                .uri("/created")
                .assertThat()
                .bodyJson()
                .extractingPath("$.message")
                .isEqualTo("CREATED");
    }

    @Test
    void leavesStringBodyAlone() {
        mvc.get().uri("/text").assertThat().hasStatusOk().bodyText().isEqualTo("plain");
    }

    @Test
    void leavesProblemDetailAlone() {
        mvc.get()
                .uri("/problem")
                .assertThat()
                .bodyJson()
                .extractingPath("$.title")
                .isEqualTo("Bad");
        mvc.get().uri("/problem").assertThat().bodyJson().doesNotHavePath("$.data");
    }

    @Test
    void doesNotWrapTwice() {
        mvc.get()
                .uri("/wrapped")
                .assertThat()
                .bodyJson()
                .extractingPath("$.data.name")
                .isEqualTo("abc");
        mvc.get().uri("/wrapped").assertThat().bodyJson().doesNotHavePath("$.data.data");
    }

    record Item(String name) {}

    @RestController
    static class TestController {

        @GetMapping("/record")
        Item record() {
            return new Item("abc");
        }

        @GetMapping("/created")
        ResponseEntity<Item> created() {
            return ResponseEntity.status(HttpStatus.CREATED).body(new Item("abc"));
        }

        @GetMapping("/text")
        String text() {
            return "plain";
        }

        @GetMapping("/problem")
        ProblemDetail problem() {
            ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
            problem.setTitle("Bad");
            return problem;
        }

        @GetMapping("/wrapped")
        ResponseDto<Item> wrapped() {
            return new ResponseDto<>(200, "OK", null, new Item("abc"));
        }
    }
}
