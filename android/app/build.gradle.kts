plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.daoddoneout.postcards"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.daoddoneout.postcards"
        minSdk = 26
        targetSdk = 35
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionName = "1.0." + (System.getenv("GITHUB_RUN_NUMBER") ?: "0")
    }

    signingConfigs {
        create("family") {
            // The key is stored encrypted in the repo; the build unlocks it with the
            // KEYSTORE_PASSPHRASE secret so every update is signed the same way.
            val pass = System.getenv("KEYSTORE_PASSPHRASE") ?: ""
            storeFile = rootProject.file("keystore/postcards.jks")
            storePassword = pass
            keyAlias = "postcards"
            keyPassword = pass
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("family")
        }
        getByName("debug") {
            signingConfig = signingConfigs.getByName("family")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.work:work-runtime-ktx:2.9.1")
}
