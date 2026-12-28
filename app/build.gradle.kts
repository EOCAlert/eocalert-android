import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// config/defaults.properties, with the values in local-android/settings.properties
// (if it exists) replacing them. See README.md.
val settings =
    Properties().apply {
        for (name in listOf("config/defaults.properties", "local-android/settings.properties")) {
            val text = providers.fileContents(rootProject.layout.projectDirectory.file(name)).asText
            text.orNull?.let { load(it.reader()) }
        }
    }

fun setting(name: String): String = settings.getProperty(name)?.trim().orEmpty()

val host = setting("EOCALERT_HOST")
require(Regex("""[a-z0-9-]+(\.[a-z0-9-]+)+""").matches(host)) {
    "EOCALERT_HOST must be only the site's name, in lowercase and without https://. Got: \"$host\""
}

android {
    namespace = "org.eocalert.app"
    compileSdk = 37

    defaultConfig {
        applicationId = setting("APPLICATION_ID")
        minSdk = 29 // Android 10, from 2019
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        buildConfigField("String", "EOCALERT_HOST", "\"$host\"")
        resValue("string", "app_name", setting("APP_NAME"))
    }

    buildFeatures {
        buildConfig = true
        resValues = true
        viewBinding = true
    }

    // Lets people choose the app's language in Android's settings.
    androidResources {
        generateLocaleConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        warningsAsErrors = true
        // New versions come out all the time: that shouldn't fail an unrelated change.
        disable += setOf("AndroidGradlePluginVersion", "GradleDependency", "NewerVersionAvailable")
    }
}

kotlin {
    compilerOptions {
        allWarningsAsErrors = true
    }
}

dependencies {
    implementation(libs.androidx.activity)
    implementation(libs.androidx.browser)
    implementation(libs.androidx.core)
    implementation(libs.androidx.splashscreen)
    testImplementation(libs.junit)
}
