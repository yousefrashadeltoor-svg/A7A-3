// Root build: plugin resolution only. Module behaviour lives in each module's build file so that
// reading a module tells you everything it needs — no hidden conventions.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.roborazzi) apply false
}

// Static analysis is wired once, here, so no module can silently opt out.
subprojects {
    apply(plugin = "io.gitlab.arturbosch.detekt")
    extensions.configure<io.gitlab.arturbosch.detekt.extensions.DetektExtension> {
        buildUponDefaultConfig = true
        config.setFrom(rootProject.files("config/detekt/detekt.yml"))
        parallel = true
        ignoreFailures = false
    }
    tasks.withType<io.gitlab.arturbosch.detekt.Detekt>().configureEach {
        jvmTarget = "17"
        reports {
            html.required.set(true)
            xml.required.set(true)
            sarif.required.set(false)
            txt.required.set(false)
        }
    }
}

// ktlint runs from its CLI artifact: one pinned version for the whole tree, no per-module plugin drift.
val ktlintClasspath: Configuration by configurations.creating {
    isCanBeConsumed = false
    isCanBeResolved = true
}
dependencies { ktlintClasspath(libs.ktlint.cli) }

val ktlintCheck by tasks.registering(JavaExec::class) {
    group = "verification"
    description = "Formats-checks every Kotlin source file against .editorconfig."
    classpath = ktlintClasspath
    mainClass.set("com.pinterest.ktlint.Main")
    args(
        "--log-level=error",
        "app/src/**/*.kt",
        "core/*/src/**/*.kt",
        "feature/*/src/**/*.kt",
        "widgets/src/**/*.kt",
        "tile/src/**/*.kt",
        "tools/**/*.kt",
        "benchmark/src/**/*.kt",
    )
    // ktlint resolves its own ignore list; build directories never contribute.
    isIgnoreExitValue = false
}

tasks.register("qualityGate") {
    group = "verification"
    description = "Everything that must be green before a commit: lint, detekt, unit tests."
    dependsOn("ktlintCheck")
    dependsOn(":core:domain:test", ":core:data:test", ":core:i18n:test", ":tools:verify:run")
}

tasks.register<Delete>("clean") {
    delete(rootProject.layout.buildDirectory)
}
