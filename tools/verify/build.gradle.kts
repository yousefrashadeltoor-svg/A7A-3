// Runs the whole domain verification suite without an Android device or an emulator.
// `./gradlew :tools:verify:run` prints one line per check and exits non-zero on the first failure.
plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

kotlin { jvmToolchain(17) }

dependencies {
    implementation(project(":core:domain"))
}

application {
    mainClass.set("com.dayflow.verify.VerifyMainKt")
}
