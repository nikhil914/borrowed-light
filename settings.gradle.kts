@file:Suppress("UnstableApiUsage")

rootProject.name = "BorrowedLight"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google\\.android.*")
                includeGroupByRegex("androidx.*")
            }
        }
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google\\.android.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
    }
}

// Android is on by default. Pass -Pborrowedlight.android=false to build the
// desktop, web and iOS targets on a machine without Google Maven or an Android SDK.
// The build scripts mark their Android-only lines with "//region android" and
// "//endregion android"; without Android we build from a copy with those lines removed.
val withAndroid = providers.gradleProperty("borrowedlight.android").orNull?.toBoolean() ?: true

fun withoutAndroid(dir: File): String {
    val name = ".noandroid.gradle.kts"
    val source = File(dir, "build.gradle.kts").readText()
    val stripped = source.replace(Regex("""(?s)[ \t]*//region android.*?//endregion android[^\n]*\n"""), "")
    val target = File(dir, name)
    if (!target.exists() || target.readText() != stripped) target.writeText(stripped)
    return name
}

include(":engine")
include(":shared")
include(":desktopApp")
include(":webApp")
if (withAndroid) {
    include(":androidApp")
} else {
    rootProject.buildFileName = withoutAndroid(rootDir)
    project(":engine").buildFileName = withoutAndroid(File(rootDir, "engine"))
    project(":shared").buildFileName = withoutAndroid(File(rootDir, "shared"))
}
