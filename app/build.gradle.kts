plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// The release key comes from the environment (a developer's shell or a GitHub Actions secret).
// Without it a release build is signed with the debug key: good for testing, not for publishing.
val releaseKeystore: String? = providers.environmentVariable("ROWCRAFT_KEYSTORE").orNull

android {
    namespace = "io.github.shourovrm.rowcraft"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.shourovrm.rowcraft"
        minSdk = 29
        targetSdk = 36
        versionCode = 3
        versionName = "0.0.3"
    }

    sourceSets["main"].kotlin.directories.add("src/main/uniffi")

    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64")
            isUniversalApk = true
        }
    }

    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = providers.environmentVariable("ROWCRAFT_KEYSTORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("ROWCRAFT_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("ROWCRAFT_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs["debug"]
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions.unitTests.isReturnDefaultValues = true
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.core.ktx)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.coroutines.android)
    // The generated engine bindings call the Rust library through JNA.
    implementation(variantOf(libs.jna) { artifactType("aar") })

    testImplementation(libs.junit4)
    testImplementation(libs.coroutines.test)
}
