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
        maven("https://jitpack.io")
    }
}

rootProject.name = "AresClient"
include(
    ":app",
    ":launcher",
    ":authentication",
    ":version_manager",
    ":download_manager",
    ":java_runtime",
    ":mod_manager",
    ":performance",
    ":touch_controls",
    ":settings",
    ":ui",
    ":native_runtime"
)
