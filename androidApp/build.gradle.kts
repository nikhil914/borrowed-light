import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}

dependencies {
    implementation(projects.shared)

    implementation(libs.androidx.activity.compose)
    implementation(libs.play.review)
    implementation(libs.play.app.update)
    implementation(libs.androidx.fragment)
}

// Release signing comes from the environment (CI secrets) or from ~/.gradle/gradle.properties.
// Without it, bundleRelease still builds, unsigned, so CI can check the R8 build on pull requests.
fun releaseSetting(name: String): String? =
    System.getenv("BORROWED_LIGHT_${name.uppercase()}")
        ?: providers.gradleProperty("borrowedlight.$name").orNull

val keystorePath = releaseSetting("keystore")

android {
    namespace = "app.borrowedlight"
    compileSdk {
        // Compose 1.13 libraries require the 37.1+ platform.
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "app.borrowedlight"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        // Bump both for every Play upload. Play rejects a versionCode it has already seen.
        versionCode = 10
        versionName = "1.5.0"
    }
    signingConfigs {
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = releaseSetting("keystore_password")
                keyAlias = releaseSetting("key_alias")
                keyPassword = releaseSetting("key_password")
            }
        }
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}
