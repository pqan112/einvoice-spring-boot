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
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation(libs.spring.cloud.gateway.server.webmvc)
    developmentOnly("org.springframework.boot:spring-boot-devtools")
    implementation(libs.springdoc.openapi.webmvc.ui)
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
}
