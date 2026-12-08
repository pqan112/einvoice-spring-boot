plugins {
    java
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

dependencies {
    // Version comes from the Boot BOM, which the spring-* plugins add. Apply this plugin only through them.
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
