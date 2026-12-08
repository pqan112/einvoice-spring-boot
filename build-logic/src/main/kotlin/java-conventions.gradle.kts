plugins {
    java
    id("com.diffplug.spotless")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

// Format only hand-written Java under src. Build output and generated code (protobuf, gRPC, OpenAPI) stay untouched.
spotless {
    java {
        target("src/*/java/**/*.java")
        targetExclude("**/build/**", "**/generated/**", "**/generated-sources/**")
        palantirJavaFormat()
        removeUnusedImports()
        formatAnnotations()
    }
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

dependencies {
    // Version comes from the Boot BOM, which the spring-* plugins add. Apply this plugin only through them.
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
