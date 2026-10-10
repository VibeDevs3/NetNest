pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "NetNest"
include(":app")
include(":core:common")
include(":core:ui")
include(":core:network")
include(":core:security")
include(":core:database")
include(":domain:device")
include(":data:device")
include(":domain:auth")
include(":data:auth")
include(":feature:setup")
include(":feature:auth")
include(":feature:dashboard")
include(":feature:profiles")
include(":feature:policies")
include(":feature:devices")
include(":feature:schedules")
include(":feature:activity")
include(":feature:settings")
include(":domain:profile")
include(":data:profile")
include(":domain:policy")
include(":data:policy")
include(":domain:schedule")
include(":data:schedule")
include(":domain:activity")
include(":data:activity")
include(":domain:health")
include(":data:health")