plugins {
    id("spring-library")
}

dependencies {
    api(project(":libs:common-web"))
    api("org.springframework:spring-web")
}
