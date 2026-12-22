pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Iptvnator for android"
include(
    ":core:model",
    ":core:network",
    ":core:database",
    ":core:player",
    ":app-mobile",
    ":app-tv"
)
