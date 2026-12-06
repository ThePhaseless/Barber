plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// The release key stays outside the repository. CI and a local release build pass it through these
// variables; without them the release APK is built unsigned.
val keystoreFile = providers.environmentVariable("BARBER_KEYSTORE_FILE").orNull

android {
    namespace = "io.github.thephaseless.barber"
    // Compose UI 1.13.1 declares minCompileSdk 37 with minor 1, so plain 37 fails checkAarMetadata.
    compileSdk { version = release(37) { minorApiLevel = 1 } }

    defaultConfig {
        applicationId = "io.github.thephaseless.barber"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    signingConfigs {
        if (keystoreFile != null) {
            create("release") {
                storeFile = file(keystoreFile)
                storePassword = providers.environmentVariable("BARBER_KEYSTORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("BARBER_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("BARBER_KEY_PASSWORD").get()
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            // The app's own code needs no keep rule: it uses no reflection, and the libraries ship theirs.
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("release")
        }
    }
    buildFeatures { compose = true }
    lint {
        warningsAsErrors = true
        // Renovate proposes the updates. These checks ask the network, so they would fail a build
        // on the day a new version comes out.
        disable += setOf("GradleDependency", "AndroidGradlePluginVersion", "NewerVersionAvailable")
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.0")
    testImplementation("junit:junit:4.13.2")
    // android.jar has only stubs of org.json; the updater's parser runs in JVM tests against this one.
    testImplementation("org.json:json:20260814")
    androidTestImplementation("androidx.test:runner:1.7.0")
}
