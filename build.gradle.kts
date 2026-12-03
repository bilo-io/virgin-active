import io.gitlab.arturbosch.detekt.Detekt
import io.gitlab.arturbosch.detekt.getSupportedKotlinVersion

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.spotless)
    alias(libs.plugins.detekt)
}

spotless {
    val ktlintVersion = libs.versions.ktlint.get()
    kotlin {
        target("shared/src/**/*.kt", "androidApp/src/**/*.kt")
        ktlint(ktlintVersion)
    }
    kotlinGradle {
        target("*.gradle.kts", "shared/*.gradle.kts", "androidApp/*.gradle.kts")
        ktlint(ktlintVersion)
    }
}

detekt {
    buildUponDefaultConfig = true
    parallel = true
    config.setFrom(files("config/detekt/detekt.yml"))
    baseline = file("config/detekt/baseline.xml")
    source.setFrom(
        fileTree("shared/src") { include("**/*.kt") },
        fileTree("androidApp/src") { include("**/*.kt") },
    )
}

dependencies {
    detektPlugins(libs.compose.rules.detekt)
}

tasks.withType<Detekt>().configureEach {
    jvmTarget = "21"
    reports {
        html.required.set(true)
        sarif.required.set(true)
        xml.required.set(false)
        txt.required.set(false)
        md.required.set(false)
    }
}

// detekt 1.23.x embeds its own Kotlin compiler; keep it off the project's newer Kotlin version.
configurations.matching { it.name == "detekt" }.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.jetbrains.kotlin") {
            useVersion(getSupportedKotlinVersion())
        }
    }
}

// The one entry point for local verification and CI: formatting, static analysis,
// shared unit tests (JVM/Android host), screenshot verification and the debug APK.
// iOS tasks are excluded because they need Xcode.
tasks.register("ciCheck") {
    group = "verification"
    description = "Runs spotless, detekt, unit tests, Roborazzi verification and the Android debug build."
    dependsOn(
        "spotlessCheck",
        "detekt",
        ":shared:testAndroidHostTest",
        ":shared:verifyRoborazziAndroidHostTest",
        ":androidApp:testDebugUnitTest",
        ":androidApp:assembleDebug",
    )
}

// The top of the test pyramid: instrumented journeys that drive the real app (MainActivity, real Koin graph,
// Ktor client and Keystore-backed token store) against the running mock API. Needs a booted emulator or device
// and the mock on the host's :8080, so it is not part of ciCheck. See docs/E2E.md.
tasks.register("e2eCheck") {
    group = "verification"
    description = "Runs the on-device end-to-end journeys against the running mock API."
    dependsOn(":androidApp:connectedDebugAndroidTest")
}
