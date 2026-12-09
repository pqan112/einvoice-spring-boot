package com.einvoice.common.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.MDC;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

@ExtendWith(OutputCaptureExtension.class)
class ProcessIdLoggingFilterTest {

    private final ProcessIdLoggingFilter filter = new ProcessIdLoggingFilter();

    @Test
    void putsValidUuidInMdcDuringChainAndClearsAfter() throws Exception {
        List<String> seen = new ArrayList<>();

        filter.doFilter(
                new MockHttpServletRequest("GET", "/x"),
                new MockHttpServletResponse(),
                (req, res) -> seen.add(MDC.get(ProcessIdLoggingFilter.MDC_KEY)));

        assertThat(seen)
                .singleElement()
                .satisfies(id -> assertThat(UUID.fromString(id)).hasToString(id));
        assertThat(MDC.get(ProcessIdLoggingFilter.MDC_KEY)).isNull();
    }

    @Test
    void usesNewIdForEachRequest() throws Exception {
        List<String> seen = new ArrayList<>();

        for (int i = 0; i < 2; i++) {
            filter.doFilter(
                    new MockHttpServletRequest("GET", "/x"),
                    new MockHttpServletResponse(),
                    (req, res) -> seen.add(MDC.get(ProcessIdLoggingFilter.MDC_KEY)));
        }

        assertThat(seen).hasSize(2).doesNotHaveDuplicates();
    }

    @Test
    void logsEndWithStatus(CapturedOutput output) throws Exception {
        filter.doFilter(new MockHttpServletRequest("GET", "/x"), new MockHttpServletResponse(), (req, res) -> {});

        assertThat(output).contains("HTTP >> end GET /x -> 200");
    }

    @Test
    void logsFailureRethrowsAndClearsMdc(CapturedOutput output) {
        assertThatThrownBy(() -> filter.doFilter(
                        new MockHttpServletRequest("GET", "/x"), new MockHttpServletResponse(), (req, res) -> {
                            throw new IllegalStateException("boom");
                        }))
                .isInstanceOf(IllegalStateException.class);

        assertThat(output).contains("HTTP >> failed GET /x IllegalStateException");
        assertThat(MDC.get(ProcessIdLoggingFilter.MDC_KEY)).isNull();
    }
}
