pluginManagement {
    includeBuild("build-logic")
}

rootProject.name = "einvoice-spring-boot"

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

include("services:bff")
include("services:invoice")
include("libs:common-web")
include("libs:invoice-api")
