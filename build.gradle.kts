plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.spotless)
}

// Formatting: ./gradlew spotlessApply fixes it, spotlessCheck only checks.
spotless {
    kotlin {
        target("app/src/**/*.kt")
        ktlint(libs.versions.ktlint.get())
    }
    kotlinGradle {
        target("*.gradle.kts", "app/*.gradle.kts")
        ktlint(libs.versions.ktlint.get())
    }
}
