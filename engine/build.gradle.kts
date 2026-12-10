import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Pure game logic: board model, GF(2) solver, curation metrics, generator, levels.
// No Compose dependency, so its tests run anywhere.
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    //region android
    alias(libs.plugins.androidMultiplatformLibrary)
    //endregion android
}

kotlin {
    iosArm64()
    iosSimulatorArm64()

    jvm {
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
    }

    wasmJs {
        browser()
    }

    //region android
    android {
        namespace = "app.borrowedlight.engine"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
    }
    //endregion android

    sourceSets {
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}
