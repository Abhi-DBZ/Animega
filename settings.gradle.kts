pluginManagement {
    includeBuild("gradle/build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
        maven(url = "https://www.jitpack.io")
    }
}

dependencyResolutionManagement {
    versionCatalogs {
        create("aniyomilibs") {
            from(files("gradle/aniyomi.versions.toml"))
        }
        create("mihonx") {
            from(files("gradle/mihon.versions.toml"))
        }
    }
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven(url = "https://www.jitpack.io")
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.9.0"
}

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

rootProject.name = "Animega"
include(":app")
include(":core-metadata")
include(":core:archive")
include(":core:common")
include(":core:metro")
include(":core:navigation")
include(":data")
include(":domain")
include(":i18n")
include(":i18n-aniyomi")
// TAIL -->
include(":i18n-tail")
// TAIL <--
include(":icons:material-symbols")
include(":icons:simple-icons")
include(":presentation-core")
include(":presentation-widget")
include(":source-api")
include(":source-local")

// Everything except the app itself lives in the modules folder
fun ProjectDescriptor.moveInto(folder: File) {
    projectDir = folder.resolve(name)
    children.forEach { it.moveInto(projectDir) }
}
rootProject.children
    .filter { it.name != "app" }
    .forEach { it.moveInto(rootDir.resolve("modules")) }
