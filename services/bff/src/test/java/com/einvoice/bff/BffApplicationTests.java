package com.einvoice.bff;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;

@SpringBootTest
class BffApplicationTests {

    @Autowired
    private Environment env;

    @Test
    void contextLoads() {}

    @Test
    void servesUnderApiContextPath() {
        assertThat(env.getProperty("server.servlet.context-path")).isEqualTo("/api");
    }

    @Test
    void usesDevProfileByDefault() {
        assertThat(env.getDefaultProfiles()).contains("dev");
    }

    @Test
    void loadsSharedDevLogging() {
        assertThat(env.getProperty("logging.level.com.einvoice")).isEqualTo("debug");
    }
}
