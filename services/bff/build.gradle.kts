plugins {
    id("spring-service")
}

dependencyManagement {
    imports {
        mavenBom("org.springframework.cloud:spring-cloud-dependencies:${libs.versions.spring.cloud.get()}")
    }
}

dependencies {
    implementation(project(":libs:common-web"))
    implementation(project(":libs:invoice-api"))
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-restclient")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation(libs.spring.cloud.gateway.server.webmvc)
    developmentOnly("org.springframework.boot:spring-boot-devtools")
    implementation(libs.springdoc.openapi.webmvc.ui)
}
