plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin { jvmToolchain(17); explicitApi() }

dependencies {
    api(project(":core:domain"))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotlin.test)
    testRuntimeOnly(libs.junit.jupiter.engine)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test { useJUnitPlatform(); testLogging { events("failed") } }
