plugins {
    id("spring-service")
}

dependencies {
    implementation(project(":libs:common-web"))
    implementation(project(":libs:invoice-api"))
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    developmentOnly("org.springframework.boot:spring-boot-devtools")
    implementation(libs.springdoc.openapi.webmvc.ui)
    implementation("org.springframework.boot:spring-boot-starter-validation")
    annotationProcessor("org.springframework.boot:spring-boot-configuration-processor")
}
