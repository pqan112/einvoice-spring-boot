package com.einvoice.bff.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
class InvoiceRouteTest {

    private static final AtomicReference<String> seenPath = new AtomicReference<>();
    private static final AtomicReference<String> seenPrefix = new AtomicReference<>();
    private static final HttpServer invoiceStub = startInvoiceStub();

    @Autowired
    private MockMvcTester mvc;

    @DynamicPropertySource
    static void invoiceUrl(DynamicPropertyRegistry registry) {
        registry.add(
                "INVOICE_URL",
                () -> "http://localhost:" + invoiceStub.getAddress().getPort());
    }

    @AfterAll
    static void stopInvoiceStub() {
        invoiceStub.stop(0);
    }

    @Test
    void forwardsInvoiceDocsWithPrefixHeader() {
        mvc.get()
                .uri("/api/invoice/v3/api-docs")
                .contextPath("/api")
                .assertThat()
                .hasStatusOk()
                .bodyText()
                .isEqualTo("{}");

        assertThat(seenPath.get()).isEqualTo("/v3/api-docs");
        assertThat(seenPrefix.get()).isEqualTo("/api/invoice");
    }

    private static HttpServer startInvoiceStub() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/", exchange -> {
                seenPath.set(exchange.getRequestURI().getPath());
                seenPrefix.set(exchange.getRequestHeaders().getFirst("X-Forwarded-Prefix"));
                byte[] body = "{}".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(body);
                }
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException("Cannot start invoice stub", e);
        }
    }
}
