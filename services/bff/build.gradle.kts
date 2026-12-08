plugins {
    id("spring-service")
}

dependencies {
    implementation(project(":libs:common-web"))
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    developmentOnly("org.springframework.boot:spring-boot-devtools")
    implementation(libs.springdoc.openapi.webmvc.ui)
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
}
